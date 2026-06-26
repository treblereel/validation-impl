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

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import jakarta.validation.metadata.ConstraintDescriptor;

public class ConstraintViolationImpl<T> implements ConstraintViolation<T> {

    private final String message;
    private final String messageTemplate;
    private final Path propertyPath;
    private final Object invalidValue;
    private final T rootBean;

    private ConstraintViolationImpl(String message, String messageTemplate,
                                     Path propertyPath, Object invalidValue, T rootBean) {
        this.message = message;
        this.messageTemplate = messageTemplate;
        this.propertyPath = propertyPath;
        this.invalidValue = invalidValue;
        this.rootBean = rootBean;
    }

    public static <T> ConstraintViolationImpl<T> of(String message,
                                                     String messageTemplate,
                                                     String propertyPath,
                                                     Object invalidValue,
                                                     T rootBean) {
        return new ConstraintViolationImpl<>(message, messageTemplate,
                new PropertyPathImpl(propertyPath), invalidValue, rootBean);
    }

    @Override
    public String getMessage() { return message; }

    @Override
    public String getMessageTemplate() { return messageTemplate; }

    @Override
    public T getRootBean() { return rootBean; }

    @Override
    @SuppressWarnings("unchecked")
    public Class<T> getRootBeanClass() {
        return rootBean != null ? (Class<T>) rootBean.getClass() : null;
    }

    @Override
    public Object getLeafBean() { return rootBean; }

    @Override
    public Object[] getExecutableParameters() { return null; }

    @Override
    public Object getExecutableReturnValue() { return null; }

    @Override
    public Path getPropertyPath() { return propertyPath; }

    @Override
    public Object getInvalidValue() { return invalidValue; }

    @Override
    public ConstraintDescriptor<?> getConstraintDescriptor() { return null; }

    @Override
    public <U> U unwrap(Class<U> type) {
        throw new jakarta.validation.ValidationException("Unwrap not supported");
    }
}