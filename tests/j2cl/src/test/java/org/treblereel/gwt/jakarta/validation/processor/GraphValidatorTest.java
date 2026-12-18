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

package org.treblereel.gwt.jakarta.validation.processor;

import com.google.j2cl.junit.apt.J2clTestInput;
import org.junit.Test;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import org.treblereel.gwt.jakarta.validation.processor.beans.graph.Customer;
import org.treblereel.gwt.jakarta.validation.processor.beans.graph.CustomerValidator;
import org.treblereel.gwt.jakarta.validation.processor.beans.graph.Customer_PhoneValidator;
import org.treblereel.gwt.jakarta.validation.processor.beans.graph.Line;
import org.treblereel.gwt.jakarta.validation.processor.beans.graph.Order;
import org.treblereel.gwt.jakarta.validation.processor.beans.graph.OrderValidator;
import org.treblereel.gwt.jakarta.validation.processor.beans.graph.TreeNode;
import org.treblereel.gwt.jakarta.validation.processor.beans.graph.TreeNodeValidator;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Optional;
import java.util.Set;

import static org.junit.Assert.*;

@J2clTestInput(GraphValidatorTest.class)
public class GraphValidatorTest {

    private static Set<String> paths(Set<? extends ConstraintViolation<?>> violations) {
        Set<String> result = new HashSet<>();
        for (ConstraintViolation<?> v : violations) {
            result.add(v.getPropertyPath().toString());
        }
        return result;
    }

    private static Set<String> setOf(String... values) {
        return new HashSet<>(Arrays.asList(values));
    }

    @Test
    public void testSelfCycleTerminates() {
        TreeNode node = new TreeNode();
        node.setNext(node);
        node.getChildren().add(node);
        assertEquals(setOf("name"), paths(TreeNodeValidator.INSTANCE.validate(node)));
    }

    @Test
    public void testLongerCycleValidatesEachNodeOncePerPath() {
        TreeNode a = new TreeNode();
        TreeNode b = new TreeNode();
        a.setNext(b);
        b.setNext(a);
        assertEquals(setOf("name", "next.name"), paths(TreeNodeValidator.INSTANCE.validate(a)));
    }

    @Test
    public void testLeafBeanIsTheNestedBean() {
        TreeNode root = new TreeNode();
        root.setName("root");
        TreeNode child = new TreeNode();
        root.getChildren().add(child);
        Set<ConstraintViolation<TreeNode>> violations = TreeNodeValidator.INSTANCE.validate(root);
        assertEquals(1, violations.size());
        ConstraintViolation<TreeNode> violation = violations.iterator().next();
        assertEquals("children[0].name", violation.getPropertyPath().toString());
        assertSame(root, violation.getRootBean());
        assertSame(child, violation.getLeafBean());
    }

    @Test
    public void testPathNodesCarryIndex() {
        TreeNode root = new TreeNode();
        root.setName("root");
        TreeNode ok = new TreeNode();
        ok.setName("ok");
        root.getChildren().add(ok);
        root.getChildren().add(new TreeNode());
        ConstraintViolation<TreeNode> violation = TreeNodeValidator.INSTANCE.validate(root).iterator().next();
        Iterator<Path.Node> nodes = violation.getPropertyPath().iterator();
        Path.Node container = nodes.next();
        Path.Node leaf = nodes.next();
        assertEquals("children", container.getName());
        assertFalse(container.isInIterable());
        assertEquals("name", leaf.getName());
        assertTrue(leaf.isInIterable());
        assertEquals(Integer.valueOf(1), leaf.getIndex());
        assertFalse(nodes.hasNext());
    }

    @Test
    public void testContainersAreCascaded() {
        Order order = new Order();
        order.getLines().add(new Line("a", 1));
        order.getLines().add(new Line(null, 1));
        order.getExtras().add(new Line("x", 0));
        order.getByCode().put("k", new Line("b", 0));
        order.setPinned(new Line[] {null, new Line(null, 2)});
        order.setMain(Optional.of(new Line(null, 1)));
        assertEquals(setOf("lines[1].sku", "extras[].qty", "byCode[k].qty", "pinned[1].sku", "main.sku"),
                paths(OrderValidator.INSTANCE.validate(order)));
    }

    @Test
    public void testSameInstanceOnTwoPathsIsReportedOnBoth() {
        Order order = new Order();
        Line shared = new Line(null, 1);
        order.getLines().add(shared);
        order.getByCode().put("s", shared);
        assertEquals(setOf("lines[0].sku", "byCode[s].sku"), paths(OrderValidator.INSTANCE.validate(order)));
    }

    @Test
    public void testNullBeanIsRejected() {
        try {
            OrderValidator.INSTANCE.validate((Order) null);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testBeansFoundByFieldAnnotationsAndNestedBeansAreValidated() {
        Customer customer = new Customer(null, new Customer.Phone(" "));
        assertEquals(setOf("name", "phone.number"), paths(CustomerValidator.INSTANCE.validate(customer)));
        assertEquals(setOf("number"), paths(Customer_PhoneValidator.INSTANCE.validate(new Customer.Phone(""))));
    }
}
