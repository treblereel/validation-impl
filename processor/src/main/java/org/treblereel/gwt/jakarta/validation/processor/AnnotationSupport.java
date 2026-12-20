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
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.WildcardType;
import javax.lang.model.util.ElementFilter;
import java.util.ArrayList;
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
    static final String VALIDATE_ON_EXECUTION = "jakarta.validation.executable.ValidateOnExecution";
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

    /**
     * The annotations of a declaration, plus those written on its type and not on the declaration
     * itself. In {@code java.lang.@NotBlank String s}, {@code String @NotEmpty [] a} or
     * {@code Outer.@NotNull Inner i} the constraint is on the type only, so
     * {@code getAnnotationMirrors()} alone would miss it. The type of a method is its return type.
     * Annotations inside the type, such as {@code List<@NotBlank String>}, are not included.
     */
    static List<AnnotationMirror> annotationsOf(Element element) {
        TypeMirror type = element instanceof ExecutableElement method ? method.getReturnType() : element.asType();
        List<AnnotationMirror> result = new ArrayList<>(element.getAnnotationMirrors());
        for (AnnotationMirror annotation : type.getAnnotationMirrors()) {
            if (result.stream().noneMatch(declared -> nameOf(declared).equals(nameOf(annotation)))) {
                result.add(annotation);
            }
        }
        return result;
    }

    /**
     * The type as it reads in a message. {@code TypeMirror.toString()} would keep type-use
     * annotations, e.g. {@code java.lang.@NotBlank String}.
     */
    static String display(TypeMirror type) {
        if (type instanceof ArrayType array) {
            return display(array.getComponentType()) + "[]";
        }
        if (type instanceof DeclaredType declared) {
            StringBuilder name = new StringBuilder(((TypeElement) declared.asElement()).getQualifiedName());
            if (!declared.getTypeArguments().isEmpty()) {
                List<String> arguments = new ArrayList<>();
                declared.getTypeArguments().forEach(argument -> arguments.add(display(argument)));
                name.append('<').append(String.join(", ", arguments)).append('>');
            }
            return name.toString();
        }
        if (type instanceof WildcardType wildcard) {
            if (wildcard.getExtendsBound() != null) {
                return "? extends " + display(wildcard.getExtendsBound());
            }
            return wildcard.getSuperBound() != null ? "? super " + display(wildcard.getSuperBound()) : "?";
        }
        return type.getKind().isPrimitive() ? type.getKind().name().toLowerCase(java.util.Locale.ROOT) : type.toString();
    }

    /** True when the element carries a constraint, a repeated-constraint container or {@code @Valid}. */
    boolean hasConstraintOrValid(Element element) {
        for (AnnotationMirror annotation : annotationsOf(element)) {
            if (isValid(annotation) || isConstraint(annotation) || isConstraintContainer(annotation)) {
                return true;
            }
        }
        return false;
    }

    /**
     * True if the class is a bean: a field of the class itself (not of its superclasses) carries a
     * Jakarta Validation annotation (a constraint, a repeated constraint container or
     * {@code @Valid}, on the field or anywhere in its type, as in {@code List<@NotNull String>}),
     * or a getter of the class or of an interface it implements does. Getter constraints are not
     * supported, but such a class must be found so that it is reported rather than skipped.
     * Constraints only on method parameters (services) do not make a bean.
     */
    boolean isBean(TypeElement type) {
        for (VariableElement field : ElementFilter.fieldsIn(type.getEnclosedElements())) {
            if (hasConstraintOrValid(field) || hasTypeUseConstraint(field.asType(), 0)) {
                return true;
            }
        }
        return declaresConstrainedGetter(type, new java.util.HashSet<>());
    }

    private boolean declaresConstrainedGetter(TypeElement type, java.util.Set<TypeElement> seen) {
        if (!seen.add(type)) {
            return false;
        }
        for (ExecutableElement method : ElementFilter.methodsIn(type.getEnclosedElements())) {
            if (method.getParameters().isEmpty()
                    && method.getReturnType().getKind() != javax.lang.model.type.TypeKind.VOID
                    && !method.getModifiers().contains(Modifier.STATIC)
                    && type.getKind() != ElementKind.RECORD
                    && hasConstraintOrValid(method)) {
                return true;
            }
        }
        for (TypeMirror implemented : type.getInterfaces()) {
            if (implemented instanceof DeclaredType declared
                    && declaresConstrainedGetter((TypeElement) declared.asElement(), seen)) {
                return true;
            }
        }
        return false;
    }

    /**
     * True when a constraint or {@code @Valid} is written anywhere in the type, as in
     * {@code List<@NotBlank String>} or {@code String @NotEmpty []}.
     */
    boolean hasConstraintInType(TypeMirror type) {
        return hasTypeUseConstraint(type, 0);
    }

    private boolean hasTypeUseConstraint(TypeMirror type, int depth) {
        if (type == null || depth > 8) {
            return false;
        }
        for (AnnotationMirror annotation : type.getAnnotationMirrors()) {
            if (isValid(annotation) || isConstraint(annotation) || isConstraintContainer(annotation)) {
                return true;
            }
        }
        if (type instanceof ArrayType array) {
            return hasTypeUseConstraint(array.getComponentType(), depth + 1);
        }
        if (type instanceof WildcardType wildcard) {
            return hasTypeUseConstraint(wildcard.getExtendsBound(), depth + 1)
                    || hasTypeUseConstraint(wildcard.getSuperBound(), depth + 1);
        }
        if (type instanceof DeclaredType declared) {
            for (TypeMirror argument : declared.getTypeArguments()) {
                if (hasTypeUseConstraint(argument, depth + 1)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Simple name of the generated validator: {@code PersonValidator} for a top-level class,
     * {@code Outer_InnerValidator} for a member class.
     */
    static String validatorSimpleName(TypeElement bean) {
        StringBuilder name = new StringBuilder(bean.getSimpleName());
        Element enclosing = bean.getEnclosingElement();
        while (enclosing instanceof TypeElement outer) {
            name.insert(0, outer.getSimpleName() + "_");
            enclosing = outer.getEnclosingElement();
        }
        return name.append("Validator").toString();
    }

    static String validatorQualifiedName(TypeElement bean) {
        String pkg = packageOf(bean);
        String name = validatorSimpleName(bean);
        return pkg.isEmpty() ? name : pkg + "." + name;
    }

    static String packageOf(Element element) {
        Element e = element;
        while (!(e instanceof PackageElement)) {
            e = e.getEnclosingElement();
        }
        return ((PackageElement) e).getQualifiedName().toString();
    }

    /**
     * Why a validator in the bean's package cannot refer to the bean, or null if it can:
     * local, anonymous and private classes, and classes nested in a private class, are out of reach.
     */
    static String unreachableReason(TypeElement bean) {
        Element e = bean;
        while (e instanceof TypeElement type) {
            if (type.getNestingKind() == NestingKind.LOCAL || type.getNestingKind() == NestingKind.ANONYMOUS) {
                return "local and anonymous classes";
            }
            if (type.getModifiers().contains(Modifier.PRIVATE)) {
                return "private classes";
            }
            e = type.getEnclosingElement();
        }
        return null;
    }

    /** Classes and records can be validated; interfaces, enums and annotation types cannot. */
    static boolean isBeanKind(TypeElement type) {
        return type.getKind() == ElementKind.CLASS || type.getKind() == ElementKind.RECORD;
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
