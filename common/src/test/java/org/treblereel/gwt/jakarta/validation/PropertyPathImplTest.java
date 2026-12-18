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

import java.util.Iterator;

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
}
