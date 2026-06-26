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

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.executable.ExecutableValidator;
import jakarta.validation.groups.Default;
import jakarta.validation.metadata.BeanDescriptor;

public abstract class AbstractValidator<T> implements Validator {

    protected abstract Set<ConstraintViolation<T>> doValidate(T bean, Set<Class<?>> activeGroups);

    @Override
    @SuppressWarnings("unchecked")
    public <B> Set<ConstraintViolation<B>> validate(B object, Class<?>... groups) {
        Set<Class<?>> activeGroups;
        if (groups.length == 0) {
            activeGroups = Set.of(Default.class);
        } else {
            activeGroups = new HashSet<>(Arrays.asList(groups));
        }
        return (Set) doValidate((T) object, activeGroups);
    }

    @Override
    public <B> Set<ConstraintViolation<B>> validateProperty(B object, String propertyName, Class<?>... groups) {
        throw new UnsupportedOperationException();
    }

    @Override
    public <B> Set<ConstraintViolation<B>> validateValue(Class<B> beanType, String propertyName, Object value, Class<?>... groups) {
        throw new UnsupportedOperationException();
    }

    @Override
    public BeanDescriptor getConstraintsForClass(Class<?> clazz) {
        throw new UnsupportedOperationException();
    }

    @Override
    public <B> B unwrap(Class<B> type) {
        throw new UnsupportedOperationException();
    }

    @Override
    public ExecutableValidator forExecutables() {
        throw new UnsupportedOperationException();
    }
}