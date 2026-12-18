/*
 * Copyright © 2026 Treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.treblereel.gwt.jakarta.validation;

import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PropertyPathImplTest {

    @Test
    void toStringReturnsPropertyName() {
        PropertyPathImpl path = new PropertyPathImpl("title");
        assertEquals("title", path.toString());
    }

    @Test
    void iteratorReturnsSingleNode() {
        PropertyPathImpl path = new PropertyPathImpl("author");
        Iterator<Path.Node> iterator = path.iterator();
        assertTrue(iterator.hasNext());
        Path.Node node = iterator.next();
        assertEquals("author", node.getName());
        assertEquals(ElementKind.PROPERTY, node.getKind());
        assertFalse(node.isInIterable());
        assertNull(node.getIndex());
        assertNull(node.getKey());
        assertFalse(iterator.hasNext());
    }

    @Test
    void containerElementsCarryIndexAndKeyOnTheFollowingNode() {
        PropertyPathImpl items = PropertyPathImpl.root().property("items");
        assertEquals("items[0].name", items.atIndex(0).property("name").toString());
        assertEquals("map[k].name", PropertyPathImpl.root().property("map").atKey("k").property("name").toString());
        assertEquals("set[].name", PropertyPathImpl.root().property("set").inIterable().property("name").toString());

        Iterator<Path.Node> nodes = items.atIndex(3).property("name").iterator();
        Path.Node first = nodes.next();
        Path.Node second = nodes.next();
        assertFalse(first.isInIterable());
        assertEquals("name", second.getName());
        assertTrue(second.isInIterable());
        assertEquals(Integer.valueOf(3), second.getIndex());
        assertFalse(nodes.hasNext());
    }

    @Test
    void pathsAreImmutable() {
        PropertyPathImpl base = PropertyPathImpl.root().property("a");
        base.property("b");
        assertEquals("a", base.toString());
        assertEquals("", PropertyPathImpl.root().toString());
    }

    @Test
    void dottedStringBecomesSeveralNodes() {
        Iterator<Path.Node> nodes = new PropertyPathImpl("address.city").iterator();
        assertEquals("address", nodes.next().getName());
        assertEquals("city", nodes.next().getName());
        assertFalse(nodes.hasNext());
    }

    @Test
    void methodParameterPath() {
        PropertyPathImpl path = PropertyPathImpl.root().method("save", String.class, Integer.class)
                .parameter("order", 0).property("name");
        assertEquals("save.order.name", path.toString());
        List<Path.Node> nodes = new ArrayList<>();
        path.forEach(nodes::add);
        assertEquals(ElementKind.METHOD, nodes.get(0).getKind());
        assertEquals(List.of(String.class, Integer.class),
                nodes.get(0).as(Path.MethodNode.class).getParameterTypes());
        assertEquals(ElementKind.PARAMETER, nodes.get(1).getKind());
        assertEquals(0, nodes.get(1).as(Path.ParameterNode.class).getParameterIndex());
        assertEquals(ElementKind.PROPERTY, nodes.get(2).getKind());
    }

    @Test
    void returnValuePath() {
        PropertyPathImpl path = PropertyPathImpl.root().method("save").returnValue();
        assertEquals("save.<return value>", path.toString());
        List<Path.Node> nodes = new ArrayList<>();
        path.forEach(nodes::add);
        assertEquals(ElementKind.RETURN_VALUE, nodes.get(1).getKind());
    }

    @Test
    void cascadedParameterElementPath() {
        PropertyPathImpl path = PropertyPathImpl.root().method("save", java.util.List.class)
                .parameter("lines", 0).atIndex(1).property("qty");
        assertEquals("save.lines[1].qty", path.toString());
    }
}
