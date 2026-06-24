package org.treblereel.gwt.jakarta.validation;

import jakarta.validation.ElementKind;
import jakarta.validation.Path;

import java.util.Collections;
import java.util.Iterator;

public class PropertyPathImpl implements Path {

    private final String propertyName;

    public PropertyPathImpl(String propertyName) {
        this.propertyName = propertyName;
    }

    @Override
    public Iterator<Node> iterator() {
        Node node = new PropertyNodeImpl(propertyName);
        return Collections.<Node>singletonList(node).iterator();
    }

    @Override
    public String toString() {
        return propertyName;
    }

    private static class PropertyNodeImpl implements Path.PropertyNode {

        private final String name;

        PropertyNodeImpl(String name) {
            this.name = name;
        }

        @Override
        public String getName() { return name; }

        @Override
        public boolean isInIterable() { return false; }

        @Override
        public Integer getIndex() { return null; }

        @Override
        public Object getKey() { return null; }

        @Override
        public ElementKind getKind() { return ElementKind.PROPERTY; }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends Path.Node> T as(Class<T> nodeType) {
            return nodeType.cast(this);
        }

        @Override
        public Class<?> getContainerClass() { return null; }

        @Override
        public Integer getTypeArgumentIndex() { return null; }

        @Override
        public String toString() { return name; }
    }
}
