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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Immutable path of nodes, e.g. {@code address.city} or {@code items[0].name}; a method
 * validation starts it with the method and a parameter or the return value, e.g.
 * {@code save.order.name} or {@code find.<return value>}. As in the Jakarta Validation model, the index or key of a container
 * element belongs to the node that follows it: in {@code items[0].name} the {@code name} node
 * is "in iterable" with index 0.
 */
public class PropertyPathImpl implements Path {

    private static final PropertyPathImpl ROOT = new PropertyPathImpl(Collections.<NodeImpl>emptyList(), null);

    private final List<NodeImpl> nodes;
    /** Container position the next appended node will carry; null when not in a container. */
    private final Position pending;

    /** A path of property nodes from a dotted string, e.g. {@code "address.city"}. */
    public PropertyPathImpl(String propertyPath) {
        List<NodeImpl> parsed = new ArrayList<>();
        for (String name : propertyPath.split("\\.")) {
            parsed.add(NodeImpl.property(name, null));
        }
        this.nodes = Collections.unmodifiableList(parsed);
        this.pending = null;
    }

    private PropertyPathImpl(List<NodeImpl> nodes, Position pending) {
        this.nodes = nodes;
        this.pending = pending;
    }

    /** The empty path of a root bean. */
    public static PropertyPathImpl root() {
        return ROOT;
    }

    /** This path followed by a property node. */
    public PropertyPathImpl property(String name) {
        return append(NodeImpl.property(name, pending));
    }

    /** This path followed by the node of a method, e.g. {@code save} in {@code save.order}. */
    public PropertyPathImpl method(String name, Class<?>... parameterTypes) {
        return append(new NodeImpl(ElementKind.METHOD, name, null,
                Collections.unmodifiableList(Arrays.<Class<?>>asList(parameterTypes)), -1));
    }

    /** This path followed by the node of a method parameter, e.g. {@code order} in {@code save.order}. */
    public PropertyPathImpl parameter(String name, int index) {
        return append(new NodeImpl(ElementKind.PARAMETER, name, null, null, index));
    }

    /** This path followed by the node of a method's return value, {@code <return value>}. */
    public PropertyPathImpl returnValue() {
        return append(new NodeImpl(ElementKind.RETURN_VALUE, "<return value>", null, null, -1));
    }

    private PropertyPathImpl append(NodeImpl node) {
        List<NodeImpl> appended = new ArrayList<>(nodes);
        appended.add(node);
        return new PropertyPathImpl(Collections.unmodifiableList(appended), null);
    }

    /** Marks the next node as an element of an indexed container (list, array). */
    public PropertyPathImpl atIndex(int index) {
        return new PropertyPathImpl(nodes, new Position(index, null));
    }

    /** Marks the next node as a value of a map entry. */
    public PropertyPathImpl atKey(Object key) {
        return new PropertyPathImpl(nodes, new Position(null, key));
    }

    /** Marks the next node as an element of a non-indexed container (set, iterable). */
    public PropertyPathImpl inIterable() {
        return new PropertyPathImpl(nodes, new Position(null, null));
    }

    @Override
    public Iterator<Node> iterator() {
        return Collections.<Node>unmodifiableList(nodes).iterator();
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < nodes.size(); i++) {
            NodeImpl node = nodes.get(i);
            if (node.position != null) {
                result.append('[');
                if (node.position.index != null) {
                    result.append(node.position.index);
                } else if (node.position.key != null) {
                    result.append(node.position.key);
                }
                result.append(']');
            }
            if (i > 0) {
                result.append('.');
            }
            result.append(node.name);
        }
        return result.toString();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PropertyPathImpl && toString().equals(o.toString());
    }

    @Override
    public int hashCode() {
        return toString().hashCode();
    }

    private static final class Position {
        private final Integer index;
        private final Object key;

        Position(Integer index, Object key) {
            this.index = index;
            this.key = key;
        }
    }

    /** A node of any kind this path has: property, method, parameter or return value. */
    private static final class NodeImpl implements Path.PropertyNode, Path.MethodNode,
            Path.ParameterNode, Path.ReturnValueNode {

        private final ElementKind kind;
        private final String name;
        private final Position position;
        private final List<Class<?>> parameterTypes;
        private final int parameterIndex;

        NodeImpl(ElementKind kind, String name, Position position, List<Class<?>> parameterTypes,
                 int parameterIndex) {
            this.kind = kind;
            this.name = name;
            this.position = position;
            this.parameterTypes = parameterTypes;
            this.parameterIndex = parameterIndex;
        }

        static NodeImpl property(String name, Position position) {
            return new NodeImpl(ElementKind.PROPERTY, name, position, null, -1);
        }

        @Override
        public List<Class<?>> getParameterTypes() { return parameterTypes; }

        @Override
        public int getParameterIndex() { return parameterIndex; }

        @Override
        public String getName() { return name; }

        @Override
        public boolean isInIterable() { return position != null; }

        @Override
        public Integer getIndex() { return position != null ? position.index : null; }

        @Override
        public Object getKey() { return position != null ? position.key : null; }

        @Override
        public ElementKind getKind() { return kind; }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends Path.Node> T as(Class<T> nodeType) {
            return (T) this;
        }

        @Override
        public Class<?> getContainerClass() { return null; }

        @Override
        public Integer getTypeArgumentIndex() { return null; }

        @Override
        public String toString() { return name; }
    }
}
