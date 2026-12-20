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
    private final Object leafBean;
    private final Object[] executableParameters;
    private final Object executableReturnValue;

    private ConstraintViolationImpl(String message, String messageTemplate,
                                     Path propertyPath, Object invalidValue, T rootBean,
                                     Object leafBean) {
        this(message, messageTemplate, propertyPath, invalidValue, rootBean, leafBean, null, null);
    }

    private ConstraintViolationImpl(String message, String messageTemplate,
                                     Path propertyPath, Object invalidValue, T rootBean,
                                     Object leafBean, Object[] executableParameters,
                                     Object executableReturnValue) {
        this.executableParameters = executableParameters;
        this.executableReturnValue = executableReturnValue;
        this.message = message;
        this.messageTemplate = messageTemplate;
        this.propertyPath = propertyPath;
        this.invalidValue = invalidValue;
        this.rootBean = rootBean;
        this.leafBean = leafBean;
    }

    /**
     * @param leafBean the bean that declares the violated constraint; differs from the root
     *                 bean for violations found through {@code @Valid}
     */
    public static <T> ConstraintViolationImpl<T> of(String message,
                                                     String messageTemplate,
                                                     Path propertyPath,
                                                     Object invalidValue,
                                                     T rootBean,
                                                     Object leafBean) {
        return new ConstraintViolationImpl<>(message, messageTemplate,
                propertyPath, invalidValue, rootBean, leafBean);
    }

    /**
     * A violation found by a method validation.
     *
     * @param executableParameters the arguments of the call, for a violation of a parameter
     * @param executableReturnValue the returned value, for a violation of the return value
     */
    public static <T> ConstraintViolationImpl<T> ofExecutable(String message,
                                                               String messageTemplate,
                                                               Path propertyPath,
                                                               Object invalidValue,
                                                               T rootBean,
                                                               Object leafBean,
                                                               Object[] executableParameters,
                                                               Object executableReturnValue) {
        return new ConstraintViolationImpl<>(message, messageTemplate, propertyPath, invalidValue,
                rootBean, leafBean, executableParameters, executableReturnValue);
    }

    public static <T> ConstraintViolationImpl<T> of(String message,
                                                     String messageTemplate,
                                                     String propertyPath,
                                                     Object invalidValue,
                                                     T rootBean) {
        return new ConstraintViolationImpl<>(message, messageTemplate,
                new PropertyPathImpl(propertyPath), invalidValue, rootBean, rootBean);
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
    public Object getLeafBean() { return leafBean; }

    @Override
    public Object[] getExecutableParameters() { return executableParameters; }

    @Override
    public Object getExecutableReturnValue() { return executableReturnValue; }

    @Override
    public Path getPropertyPath() { return propertyPath; }

    @Override
    public Object getInvalidValue() { return invalidValue; }

    @Override
    public ConstraintDescriptor<?> getConstraintDescriptor() { return null; }

    @Override
    public String toString() {
        return "ConstraintViolationImpl{propertyPath=" + propertyPath + ", message='" + message + "'}";
    }

    @Override
    public <U> U unwrap(Class<U> type) {
        throw new jakarta.validation.ValidationException("Unwrap not supported");
    }
}