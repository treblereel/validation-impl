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