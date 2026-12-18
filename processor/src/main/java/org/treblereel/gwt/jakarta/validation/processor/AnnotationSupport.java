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

package org.treblereel.gwt.jakarta.validation.processor;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Helpers for reading constraint annotations from the javax.lang.model API.
 */
final class AnnotationSupport {

    static final String VALID = "jakarta.validation.Valid";
    static final String CONSTRAINT = "jakarta.validation.Constraint";
    static final String DEFAULT_GROUP = "jakarta.validation.groups.Default";
    static final String GROUP_SEQUENCE = "jakarta.validation.GroupSequence";
    static final String CONVERT_GROUP = "jakarta.validation.groups.ConvertGroup";
    static final String CONSTRAINT_VALIDATOR = "jakarta.validation.ConstraintValidator";
    static final String CONSTRAINT_VALIDATOR_CONTEXT = "jakarta.validation.ConstraintValidatorContext";

    private final ProcessingEnvironment env;

    AnnotationSupport(ProcessingEnvironment env) {
        this.env = env;
    }

    static String nameOf(AnnotationMirror annotation) {
        return annotation.getAnnotationType().toString();
    }

    static String simpleNameOf(AnnotationMirror annotation) {
        return annotation.getAnnotationType().asElement().getSimpleName().toString();
    }

    boolean isValid(AnnotationMirror annotation) {
        return VALID.equals(nameOf(annotation));
    }

    /** True for built-in constraints and for annotations meta-annotated with {@code @Constraint}. */
    boolean isConstraint(AnnotationMirror annotation) {
        return ConstraintValidatorRegistry.isConstraint(nameOf(annotation))
                || constraintMetaAnnotation(annotation) != null;
    }

    AnnotationMirror constraintMetaAnnotation(AnnotationMirror annotation) {
        Element type = annotation.getAnnotationType().asElement();
        for (AnnotationMirror meta : type.getAnnotationMirrors()) {
            if (CONSTRAINT.equals(nameOf(meta))) {
                return meta;
            }
        }
        return null;
    }

    /** True for the container a repeated constraint is wrapped into, e.g. {@code @Pattern.List}. */
    boolean isConstraintContainer(AnnotationMirror annotation) {
        AnnotationValue value = explicitValue(annotation, "value");
        if (value == null || !(value.getValue() instanceof List<?> items) || items.isEmpty()) {
            return false;
        }
        Object first = ((AnnotationValue) items.get(0)).getValue();
        return first instanceof AnnotationMirror nested && isConstraint(nested);
    }

    /** True when the element carries a constraint, a repeated-constraint container or {@code @Valid}. */
    boolean hasConstraintOrValid(Element element) {
        for (AnnotationMirror annotation : element.getAnnotationMirrors()) {
            if (isValid(annotation) || isConstraint(annotation) || isConstraintContainer(annotation)) {
                return true;
            }
        }
        return false;
    }

    /** Value of an attribute, falling back to its declared default. */
    AnnotationValue value(AnnotationMirror annotation, String name) {
        return find(env.getElementUtils().getElementValuesWithDefaults(annotation), name);
    }

    /** Value of an attribute only when it is written explicitly at the use site. */
    AnnotationValue explicitValue(AnnotationMirror annotation, String name) {
        return find(annotation.getElementValues(), name);
    }

    Map<String, AnnotationValue> explicitValues(AnnotationMirror annotation) {
        Map<String, AnnotationValue> result = new LinkedHashMap<>();
        annotation.getElementValues().forEach(
                (key, value) -> result.put(key.getSimpleName().toString(), value));
        return result;
    }

    /**
     * Attribute values usable as {@code {name}} message parameters: scalar attributes,
     * with defaults applied.
     */
    Map<String, String> messageParameters(AnnotationMirror annotation) {
        Map<String, String> result = new LinkedHashMap<>();
        env.getElementUtils().getElementValuesWithDefaults(annotation).forEach((key, value) -> {
            if (key.getSimpleName().contentEquals("message")) {
                return;
            }
            Object v = value.getValue();
            if (v instanceof String || v instanceof Number || v instanceof Boolean
                    || v instanceof Character) {
                result.put(key.getSimpleName().toString(), v.toString());
            } else if (v instanceof VariableElement enumConstant) {
                result.put(key.getSimpleName().toString(), enumConstant.getSimpleName().toString());
            }
        });
        return result;
    }

    boolean hasAttribute(TypeElement annotationType, String name) {
        for (Element member : annotationType.getEnclosedElements()) {
            if (member instanceof ExecutableElement && member.getSimpleName().contentEquals(name)) {
                return true;
            }
        }
        return false;
    }

    private static AnnotationValue find(
            Map<? extends ExecutableElement, ? extends AnnotationValue> values, String name) {
        for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry : values.entrySet()) {
            if (entry.getKey().getSimpleName().contentEquals(name)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
