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

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ValidationException;

/**
 * Context passed to {@code ConstraintValidator.isValid(value, context)} by generated validators.
 *
 * <p>Supports disabling the default violation and adding violations with custom message
 * templates, filled in like annotation messages (see {@link Messages}). Custom property
 * paths ({@code addPropertyNode} and friends) are not supported and fail loudly.
 */
public final class ConstraintValidatorContextImpl implements ConstraintValidatorContext {

    private final String defaultTemplate;
    private final Object validatedValue;
    private final String[] attributes;
    private final List<String> customTemplates = new ArrayList<>();
    private boolean defaultDisabled;

    /**
     * @param attributes attribute names and values, alternating: {@code "min", "3", "max", "8"}
     */
    public ConstraintValidatorContextImpl(String defaultTemplate, Object validatedValue, String... attributes) {
        this.defaultTemplate = defaultTemplate;
        this.validatedValue = validatedValue;
        this.attributes = attributes;
    }

    @Override
    public void disableDefaultConstraintViolation() {
        defaultDisabled = true;
    }

    @Override
    public String getDefaultConstraintMessageTemplate() {
        return defaultTemplate;
    }

    @Override
    public ConstraintViolationBuilder buildConstraintViolationWithTemplate(String messageTemplate) {
        return new Builder(messageTemplate);
    }

    @Override
    public <T> T unwrap(Class<T> type) {
        throw new ValidationException("Unwrap not supported");
    }

    /** Message templates of the violations to report; parallel to {@link #getMessages()}. */
    public List<String> getMessageTemplates() {
        List<String> result = new ArrayList<>();
        if (!defaultDisabled) {
            result.add(defaultTemplate);
        }
        result.addAll(customTemplates);
        return result;
    }

    /** Interpolated messages of the violations to report. */
    public List<String> getMessages() {
        List<String> result = new ArrayList<>();
        for (String template : getMessageTemplates()) {
            result.add(Messages.interpolate(template, validatedValue, attributes));
        }
        return result;
    }

    private final class Builder implements ConstraintViolationBuilder {

        private final String template;

        Builder(String template) {
            this.template = template;
        }

        @Override
        public ConstraintValidatorContext addConstraintViolation() {
            customTemplates.add(template);
            return ConstraintValidatorContextImpl.this;
        }

        @Override
        public NodeBuilderDefinedContext addNode(String name) {
            throw unsupported();
        }

        @Override
        public NodeBuilderCustomizableContext addPropertyNode(String name) {
            throw unsupported();
        }

        @Override
        public LeafNodeBuilderCustomizableContext addBeanNode() {
            throw unsupported();
        }

        @Override
        public ContainerElementNodeBuilderCustomizableContext addContainerElementNode(
                String name, Class<?> containerType, Integer typeArgumentIndex) {
            throw unsupported();
        }

        @Override
        public NodeBuilderDefinedContext addParameterNode(int index) {
            throw unsupported();
        }

        private UnsupportedOperationException unsupported() {
            return new UnsupportedOperationException(
                    "Custom property paths in ConstraintValidatorContext are not supported");
        }
    }
}
