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
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Immutable property path made of property nodes, e.g. {@code address.city} or
 * {@code items[0].name}. As in the Jakarta Validation model, the index or key of a container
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
            parsed.add(new NodeImpl(name, null));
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
        List<NodeImpl> appended = new ArrayList<>(nodes);
        appended.add(new NodeImpl(name, pending));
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

    private static final class NodeImpl implements Path.PropertyNode {

        private final String name;
        private final Position position;

        NodeImpl(String name, Position position) {
            this.name = name;
            this.position = position;
        }

        @Override
        public String getName() { return name; }

        @Override
        public boolean isInIterable() { return position != null; }

        @Override
        public Integer getIndex() { return position != null ? position.index : null; }

        @Override
        public Object getKey() { return position != null ? position.key : null; }

        @Override
        public ElementKind getKind() { return ElementKind.PROPERTY; }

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
