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

import java.util.HashSet;
import java.util.Set;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.executable.ExecutableValidator;
import jakarta.validation.groups.Default;
import jakarta.validation.metadata.BeanDescriptor;

/**
 * Base class of generated validators.
 *
 * <p>Only {@link #validate} is supported; the other {@link Validator} methods throw
 * {@link UnsupportedOperationException}.
 */
public abstract class AbstractValidator<T> implements Validator {

    /**
     * Validates the bean's own constraints and cascades into {@code @Valid} properties.
     *
     * @param path path of the bean from the root; empty for the root bean
     */
    protected abstract void doValidate(T bean, ValidationContext<?> context, PropertyPathImpl path);

    @Override
    @SuppressWarnings("unchecked")
    public <B> Set<ConstraintViolation<B>> validate(B object, Class<?>... groups) {
        if (object == null) {
            throw new IllegalArgumentException("The object to validate must not be null");
        }
        if (groups == null) {
            throw new IllegalArgumentException("The groups must not be null");
        }
        Set<Class<?>> activeGroups = new HashSet<>();
        for (Class<?> group : groups) {
            if (group == null) {
                throw new IllegalArgumentException("The groups must not contain null");
            }
            activeGroups.add(group);
        }
        if (activeGroups.isEmpty()) {
            activeGroups.add(Default.class);
        }
        ValidationContext<B> context = new ValidationContext<>(object, activeGroups);
        validateInto((T) object, context, PropertyPathImpl.root());
        return context.getViolations();
    }

    /**
     * Validates a bean that is part of a larger graph, adding violations to {@code context}.
     * Called by generated code for {@code @Valid} properties. A bean that is already being
     * validated higher up the current path is skipped, so cyclic graphs terminate.
     */
    public final void validateInto(T bean, ValidationContext<?> context, PropertyPathImpl path) {
        if (!context.enter(bean)) {
            return;
        }
        try {
            doValidate(bean, context, path);
        } finally {
            context.leave();
        }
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
