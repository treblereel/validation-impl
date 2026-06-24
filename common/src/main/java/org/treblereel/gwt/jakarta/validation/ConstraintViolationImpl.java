package org.treblereel.gwt.jakarta.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import jakarta.validation.metadata.ConstraintDescriptor;

public class ConstraintViolationImpl<T> implements ConstraintViolation<T> {

    private final String messageTemplate;
    private final Path propertyPath;
    private final Object invalidValue;
    private final T rootBean;

    private ConstraintViolationImpl(String messageTemplate, Path propertyPath,
                                     Object invalidValue, T rootBean) {
        this.messageTemplate = messageTemplate;
        this.propertyPath = propertyPath;
        this.invalidValue = invalidValue;
        this.rootBean = rootBean;
    }

    public static <T> ConstraintViolationImpl<T> of(String messageTemplate,
                                                     String propertyPath,
                                                     Object invalidValue,
                                                     T rootBean) {
        return new ConstraintViolationImpl<>(messageTemplate,
                new PropertyPathImpl(propertyPath), invalidValue, rootBean);
    }

    @Override
    public String getMessage() { return messageTemplate; }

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
