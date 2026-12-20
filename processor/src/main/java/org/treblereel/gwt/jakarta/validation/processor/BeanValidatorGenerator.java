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


import freemarker.template.Configuration;
import freemarker.template.Template;

import javax.annotation.processing.Filer;
import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.*;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.WildcardType;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import java.io.Writer;
import java.util.*;

/**
 * Generates {@code <Bean>Validator} for a bean.
 *
 * <p>Anything the generated code cannot honour is reported as a compile error rather than
 * skipped: a validator that silently ignores a constraint reports invalid beans as valid.
 */
public class BeanValidatorGenerator {

    private static final Set<String> COMMON_ATTRIBUTES = Set.of("message", "groups", "payload");
    private static final Set<String> CONTAINER_TYPES = Set.of(
            "java.lang.Iterable", "java.util.Map", "java.util.Optional");

    private final AptContext context;
    private final AnnotationSupport annotations;
    private final Configuration freemarkerConfig;

    /** Errors reported while building the bean currently being processed. */
    private int errors;
    /** Package of the bean being processed, where its validator is generated. */
    private String currentPackage;

    public BeanValidatorGenerator(AptContext context) {
        this.context = context;
        this.annotations = new AnnotationSupport(context.getProcessingEnv());
        this.freemarkerConfig = new Configuration(Configuration.VERSION_2_3_30);
        this.freemarkerConfig.setClassLoaderForTemplateLoading(
                getClass().getClassLoader(), "templates");
    }

    /** Generates the validator; returns false when the bean was rejected or generation failed. */
    public boolean generate(TypeElement beanElement) {
        // Already generated in an earlier round, or shipped by a library built with this processor.
        if (validatorExists(beanElement)) {
            return true;
        }
        BeanInfo beanInfo = buildBeanInfo(beanElement);
        if (beanInfo == null) {
            return false;
        }

        try {
            String validatorName = AnnotationSupport.validatorSimpleName(beanElement);
            String qualifiedName = AnnotationSupport.validatorQualifiedName(beanElement);

            Map<String, Object> model = new HashMap<>();
            model.put("packageName", beanInfo.getPackageName());
            model.put("beanType", beanElement.getQualifiedName().toString());
            model.put("validatorName", validatorName);
            model.put("properties", beanInfo.getProperties());
            model.put("userMessages", !context.getUserMessages().isEmpty());

            Filer filer = env().getFiler();
            JavaFileObject sourceFile = filer.createSourceFile(qualifiedName, beanElement);
            Template template = freemarkerConfig.getTemplate("validator.ftl");

            try (Writer writer = sourceFile.openWriter()) {
                template.process(model, writer);
            }
            return true;
        } catch (Exception e) {
            env().getMessager().printMessage(Diagnostic.Kind.ERROR,
                    "Failed to generate validator: " + e.getMessage(), beanElement);
            return false;
        }
    }

    /** Builds the bean model; returns null if the bean uses anything that is not supported. */
    BeanInfo buildBeanInfo(TypeElement element) {
        errors = 0;
        String packageName = env().getElementUtils()
                .getPackageOf(element).getQualifiedName().toString();
        String simpleName = element.getSimpleName().toString();

        currentPackage = packageName;

        String unreachable = AnnotationSupport.unreachableReason(element);
        if (unreachable != null) {
            error("Validation is not supported for " + unreachable + ": '" + simpleName
                    + "' cannot be referenced from a generated validator", element);
        }
        if (hasAnnotation(element, AnnotationSupport.GROUP_SEQUENCE)) {
            error("Redefining the default group with @GroupSequence is not supported yet", element);
        }
        for (TypeElement type : typeHierarchy(element)) {
            checkExecutables(element, type);
        }

        List<PropertyInfo> properties = new ArrayList<>();
        Set<String> methodNames = new HashSet<>();
        for (VariableElement field : hierarchyFields(element)) {
            PropertyInfo property = buildProperty(element, field, methodNames);
            if (property != null) {
                properties.add(property);
            }
        }

        return errors == 0 ? new BeanInfo(element, packageName, simpleName, properties) : null;
    }

    private PropertyInfo buildProperty(TypeElement bean, VariableElement field, Set<String> methodNames) {
        checkContainerElements(Subject.of(field), field.asType(), true);
        for (AnnotationMirror annotation : field.getAnnotationMirrors()) {
            String name = AnnotationSupport.nameOf(annotation);
            if (name.equals(AnnotationSupport.CONVERT_GROUP) || name.equals(AnnotationSupport.CONVERT_GROUP + ".List")) {
                error("Group conversion (@ConvertGroup) is not supported yet", field, annotation);
            }
        }

        List<ConstraintInfo> constraints = extractConstraints(Subject.of(field));
        boolean cascaded = hasValidAnnotation(field);
        if (constraints.isEmpty() && !cascaded) {
            return null;
        }

        String fieldName = field.getSimpleName().toString();
        if (field.getModifiers().contains(Modifier.STATIC)) {
            error("Constraints on static field '" + fieldName + "' are not supported", field);
            return null;
        }

        ExecutableElement getter = findGetter(bean, fieldName);
        if (getter == null) {
            error("No getter found for constrained field '" + fieldName + "'", field);
            return null;
        }
        if (getter.getModifiers().contains(Modifier.PRIVATE)) {
            error("Getter '" + getter.getSimpleName() + "' of constrained field '" + fieldName
                    + "' must not be private", getter);
            return null;
        }
        TypeElement getterOwner = (TypeElement) getter.getEnclosingElement();
        if (!getter.getModifiers().contains(Modifier.PUBLIC) && !packageOf(getterOwner).equals(currentPackage)) {
            error("Getter '" + getter.getSimpleName() + "' declared in " + getterOwner.getQualifiedName()
                    + " is not accessible from package '" + currentPackage + "' where "
                    + bean.getSimpleName() + "Validator is generated; make it public", bean);
            return null;
        }

        // A field hidden by a subclass field of the same name still needs its own method.
        String methodName = "validate_" + fieldName;
        if (!methodNames.add(methodName)) {
            methodName = methodName + "_" + field.getEnclosingElement().getSimpleName();
            methodNames.add(methodName);
        }

        String cascadedValidatorFqn = null;
        String returnType = field.asType().toString();
        String cascadeKind = null;
        if (cascaded) {
            Cascade cascade = cascadeTarget(Subject.of(field), true);
            if (cascade == null) {
                return null;
            }
            TypeElement target = cascade.target();
            cascadedValidatorFqn = AnnotationSupport.validatorQualifiedName(target);
            returnType = target.getQualifiedName().toString();
            cascadeKind = cascade.kind();
        }

        return new PropertyInfo(fieldName, getter.getSimpleName().toString(),
                returnType, constraints, cascaded, cascadedValidatorFqn, methodName, cascadeKind);
    }

    Set<TypeElement> collectCascadedTypes(TypeElement element) {
        Set<TypeElement> result = new LinkedHashSet<>();
        for (VariableElement field : hierarchyFields(element)) {
            if (hasValidAnnotation(field)) {
                Cascade cascade = cascadeTarget(Subject.of(field), false);
                if (cascade != null) {
                    result.add(cascade.target());
                }
            }
        }
        return result;
    }

    // ---------------------------------------------------------------- unsupported features

    /** Fields of the bean and its superclasses, the top-most superclass first. */
    private List<VariableElement> hierarchyFields(TypeElement element) {
        Deque<TypeElement> classes = new ArrayDeque<>();
        for (TypeElement type = element; type != null; type = superclassOf(type)) {
            classes.push(type);
        }
        List<VariableElement> fields = new ArrayList<>();
        for (TypeElement type : classes) {
            fields.addAll(ElementFilter.fieldsIn(type.getEnclosedElements()));
        }
        return fields;
    }

    private static TypeElement superclassOf(TypeElement type) {
        TypeMirror superType = type.getSuperclass();
        if (superType.getKind() != TypeKind.DECLARED) {
            return null;
        }
        TypeElement superElement = (TypeElement) ((DeclaredType) superType).asElement();
        return superElement.getQualifiedName().contentEquals("java.lang.Object") ? null : superElement;
    }

    /** The bean, its superclasses and every interface they implement, excluding Object. */
    private Set<TypeElement> typeHierarchy(TypeElement element) {
        Set<TypeElement> result = new LinkedHashSet<>();
        Deque<TypeElement> queue = new ArrayDeque<>();
        queue.add(element);
        while (!queue.isEmpty()) {
            TypeElement type = queue.poll();
            if (type.getQualifiedName().contentEquals("java.lang.Object") || !result.add(type)) {
                continue;
            }
            for (TypeMirror superType : env().getTypeUtils().directSupertypes(type.asType())) {
                queue.add((TypeElement) ((DeclaredType) superType).asElement());
            }
        }
        return result;
    }

    /**
     * Constraints on getters, static methods and constructor parameters anywhere in the
     * hierarchy: not supported. Parameters and return values of other methods are validated by
     * an integration through {@link ExecutableValidation}, not by the bean's validator.
     */
    private void checkExecutables(TypeElement bean, TypeElement type) {
        for (Element member : type.getEnclosedElements()) {
            if (!(member instanceof ExecutableElement executable)) {
                continue;
            }
            // A record copies its components' annotations to the implicit canonical constructor and
            // accessors (and compact-constructor parameters); only the fields count for those.
            if (type.getKind() == ElementKind.RECORD
                    && (!isExplicit(executable) || isPropagatedAccessor(type, executable))) {
                continue;
            }
            // Report inherited members on the bean: their own source may not be part of this compilation.
            Element where = type.equals(bean) ? executable : bean;
            String origin = type.equals(bean) ? "" : " (" + type.getQualifiedName() + "." + executable.getSimpleName() + ")";
            boolean constructor = executable.getKind() == ElementKind.CONSTRUCTOR;
            boolean isStatic = executable.getModifiers().contains(Modifier.STATIC);
            if (annotations.hasConstraintOrValid(executable)) {
                if (isGetter(executable)) {
                    error("Constraints on methods are not supported; annotate the field instead" + origin, where);
                } else if (isStatic) {
                    error("Constraints on static methods are not supported" + origin, where);
                }
            }
            for (VariableElement parameter : executable.getParameters()) {
                if (!annotations.hasConstraintOrValid(parameter)
                        || (type.getKind() == ElementKind.RECORD && !isExplicit(parameter))) {
                    continue;
                }
                Element at = type.equals(bean) ? parameter : bean;
                if (constructor) {
                    error("Constructor parameter constraints are not supported" + origin, at);
                } else if (isStatic) {
                    error("Constraints on static methods are not supported" + origin, at);
                }
            }
        }
    }

    /**
     * Rejects constraints on type arguments such as {@code List<@NotBlank String>}. Arrays are not
     * inspected: javac also places a declaration constraint like {@code @Size String[] f} on the
     * array's element type, which is indistinguishable from a container-element constraint.
     */
    private void checkContainerElements(Subject field, TypeMirror type, boolean topLevel) {
        if (!topLevel) {
            for (AnnotationMirror annotation : type.getAnnotationMirrors()) {
                if (annotations.isValid(annotation) || annotations.isConstraint(annotation)) {
                    error("Container element constraints such as List<@NotBlank String> are not"
                            + " supported yet (" + field.description() + ")", field.element());
                    return;
                }
            }
        }
        if (type instanceof DeclaredType declared) {
            for (TypeMirror argument : declared.getTypeArguments()) {
                checkContainerElements(field, argument, false);
            }
        } else if (type instanceof WildcardType wildcard) {
            if (wildcard.getExtendsBound() != null) {
                checkContainerElements(field, wildcard.getExtendsBound(), false);
            }
            if (wildcard.getSuperBound() != null) {
                checkContainerElements(field, wildcard.getSuperBound(), false);
            }
        }
    }

    /**
     * How a {@code @Valid} property is traversed ({@code BEAN}, {@code LIST}, {@code ITERABLE},
     * {@code MAP} values, {@code ARRAY}, {@code OPTIONAL}) and the bean type validated in it.
     */
    record Cascade(String kind, TypeElement target) {
    }

    /**
     * What a constraint or {@code @Valid} is declared on: a field, a method parameter or a
     * method (its return value), with the type validated and how messages name it.
     */
    record Subject(Element element, TypeMirror type, String description) {

        static Subject of(VariableElement field) {
            return new Subject(field, field.asType(), "field '" + field.getSimpleName() + "'");
        }
    }

    /** Cascade of a {@code @Valid} field, or null (reported when {@code report} is set). */
    private Cascade cascadeTarget(Subject field, boolean report) {
        TypeMirror type = field.type();
        String kind;
        TypeMirror elementType;

        if (type instanceof ArrayType array) {
            kind = "ARRAY";
            elementType = array.getComponentType();
        } else if (!(type instanceof DeclaredType)) {
            return rejectCascade(field, report, "type " + AnnotationSupport.display(type));
        } else {
            DeclaredType map = asSupertype(type, "java.util.Map");
            DeclaredType iterable = asSupertype(type, "java.lang.Iterable");
            DeclaredType optional = asSupertype(type, "java.util.Optional");
            if (map != null) {
                kind = "MAP";
                elementType = typeArgument(map, 1);
            } else if (optional != null) {
                kind = "OPTIONAL";
                elementType = typeArgument(optional, 0);
            } else if (iterable != null) {
                kind = asSupertype(type, "java.util.List") != null ? "LIST" : "ITERABLE";
                elementType = typeArgument(iterable, 0);
            } else {
                kind = "BEAN";
                elementType = type;
            }
        }

        if (elementType instanceof WildcardType wildcard) {
            elementType = wildcard.getExtendsBound();
        }
        if (elementType == null) {
            return rejectCascade(field, report, "containers without a concrete element type");
        }
        if (!(elementType instanceof DeclaredType declared)) {
            return rejectCascade(field, report, "elements of type " + AnnotationSupport.display(elementType));
        }
        if (!kind.equals("BEAN") && isContainer(elementType)) {
            return rejectCascade(field, report, "nested containers");
        }

        TypeElement target = (TypeElement) declared.asElement();
        String pkg = packageOf(target);
        String what = kind.equals("BEAN") ? "" : "elements of ";
        if (!AnnotationSupport.isBeanKind(target)) {
            return rejectCascade(field, report, what + target.getKind().toString().toLowerCase(Locale.ROOT) + " types");
        } else if (pkg.startsWith("java.") || pkg.startsWith("javax.")) {
            return rejectCascade(field, report, what + "JDK types");
        } else if (AnnotationSupport.unreachableReason(target) != null) {
            return rejectCascade(field, report, what + AnnotationSupport.unreachableReason(target));
        }
        return new Cascade(kind, target);
    }

    private Cascade rejectCascade(Subject field, boolean report, String reason) {
        if (report) {
            error("@Valid on " + field.description() + " is not supported for "
                    + reason + " yet", field.element());
        }
        return null;
    }

    /** {@code type} viewed as {@code fqn} with resolved type arguments, or null if it is not one. */
    private DeclaredType asSupertype(TypeMirror type, String fqn) {
        Types types = env().getTypeUtils();
        TypeElement wanted = env().getElementUtils().getTypeElement(fqn);
        if (wanted == null) {
            return null;
        }
        Deque<TypeMirror> queue = new ArrayDeque<>();
        queue.add(type);
        while (!queue.isEmpty()) {
            TypeMirror current = queue.poll();
            if (current instanceof DeclaredType declared
                    && types.isSameType(types.erasure(current), types.erasure(wanted.asType()))) {
                return declared;
            }
            queue.addAll(types.directSupertypes(current));
        }
        return null;
    }

    private static TypeMirror typeArgument(DeclaredType type, int index) {
        List<? extends TypeMirror> arguments = type.getTypeArguments();
        return arguments.size() > index ? arguments.get(index) : null;
    }

    private boolean isContainer(TypeMirror type) {
        Types types = env().getTypeUtils();
        for (String container : CONTAINER_TYPES) {
            TypeElement containerElement = env().getElementUtils().getTypeElement(container);
            if (containerElement != null
                    && types.isAssignable(types.erasure(type), types.erasure(containerElement.asType()))) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- constraints

    private List<ConstraintInfo> extractConstraints(Subject field) {
        List<ConstraintInfo> constraints = new ArrayList<>();

        for (AnnotationMirror annotation : AnnotationSupport.annotationsOf(field.element())) {
            if (annotations.isConstraintContainer(annotation)) {
                error("Repeated constraints (@" + annotationDisplayName(annotation)
                        + ") are not supported yet", field.element(), annotation);
                continue;
            }
            if (!annotations.isConstraint(annotation)) {
                continue;
            }

            String annotationName = AnnotationSupport.nameOf(annotation);
            ConstraintValidatorRegistry.ConstraintMapping mapping =
                    ConstraintValidatorRegistry.getMapping(annotationName);
            boolean builtIn = mapping != null;
            if (!builtIn) {
                mapping = discoverCustomValidator(field, annotation);
                if (mapping == null) continue;
            }

            String defaultTemplate = "{" + annotationName + ".message}";
            AnnotationValue messageValue = annotations.value(annotation, "message");
            String messageTemplate = messageValue != null && messageValue.getValue() instanceof String s
                    ? s : defaultTemplate;

            if (!checkAttributes(field, annotation, mapping, builtIn, messageTemplate)) continue;

            List<String> initArgs = new ArrayList<>();
            for (String paramName : mapping.initParameterNames) {
                String literal = formatAsJavaLiteral(annotations.value(annotation, paramName));
                if (literal == null) {
                    error("Attribute '" + paramName + "' of @" + AnnotationSupport.simpleNameOf(annotation)
                            + " cannot be passed to initialize(...): array and annotation values"
                            + " are not supported", field.element(), annotation);
                    break;
                }
                initArgs.add(literal);
            }
            if (initArgs.size() != mapping.initParameterNames.size()) continue;

            List<String> attributes = new ArrayList<>();
            annotations.messageParameters(annotation).forEach((name, value) -> {
                attributes.add(escapeJavaString(name));
                attributes.add(escapeJavaString(value));
            });

            constraints.add(new ConstraintInfo(
                    mapping.validatorSimpleName, mapping.validatorPackage, escapeJavaString(messageTemplate),
                    initArgs, extractGroups(annotation), mapping.usesContext, attributes));
        }

        return constraints;
    }

    /**
     * Explicit attributes that never reach the validator would be silently ignored. A custom
     * constraint's attribute is also used when its message references it, or when the
     * validator gets a context (templates it adds may reference any attribute).
     */
    private boolean checkAttributes(Subject field, AnnotationMirror annotation,
                                    ConstraintValidatorRegistry.ConstraintMapping mapping,
                                    boolean builtIn, String messageTemplate) {
        boolean ok = true;
        for (String attribute : annotations.explicitValues(annotation).keySet()) {
            if (COMMON_ATTRIBUTES.contains(attribute) || mapping.initParameterNames.contains(attribute)) {
                continue;
            }
            if (!builtIn && (mapping.usesContext || mentions(messageTemplate, attribute))) {
                continue;
            }
            String constraint = "@" + AnnotationSupport.simpleNameOf(annotation);
            if (builtIn) {
                error("Attribute '" + attribute + "' of " + constraint
                        + " is not supported by this implementation", field.element(), annotation);
            } else {
                error("Attribute '" + attribute + "' of " + constraint + " is not passed to "
                        + mapping.validatorSimpleName + ": add a parameter named '" + attribute
                        + "' to its initialize(...) method", field.element(), annotation);
            }
            ok = false;
        }
        return ok;
    }

    /** True if the template, or the text of the file key it consists of, uses {@code {attribute}}. */
    private boolean mentions(String template, String attribute) {
        String placeholder = "{" + attribute + "}";
        if (template.contains(placeholder)) {
            return true;
        }
        String text = template.startsWith("{") && template.endsWith("}")
                ? context.getUserMessages().get(template.substring(1, template.length() - 1)) : null;
        return text != null && text.contains(placeholder);
    }

    private ConstraintValidatorRegistry.ConstraintMapping discoverCustomValidator(
            Subject field, AnnotationMirror annotation) {
        TypeElement annotationType = (TypeElement) annotation.getAnnotationType().asElement();
        String constraint = "@" + annotationType.getSimpleName();

        AnnotationMirror constraintMeta = annotations.constraintMetaAnnotation(annotation);
        AnnotationValue validatedByValue = constraintMeta == null
                ? null : annotations.value(constraintMeta, "validatedBy");
        @SuppressWarnings("unchecked")
        List<? extends AnnotationValue> validators = validatedByValue == null
                ? List.of() : (List<? extends AnnotationValue>) validatedByValue.getValue();

        if (validators.isEmpty()) {
            error(constraint + " has no validator in this implementation (composed constraints"
                    + " and constraints without validatedBy are not supported yet)", field.element(), annotation);
            return null;
        }
        if (validators.size() > 1) {
            error(constraint + " declares several validators; only one validator per constraint"
                    + " is supported", field.element(), annotation);
            return null;
        }

        TypeMirror validatorType = (TypeMirror) validators.get(0).getValue();
        TypeElement validatorElement = (TypeElement) env().getTypeUtils().asElement(validatorType);
        if (validatorElement == null) {
            error("Cannot resolve the validator of " + constraint, field.element(), annotation);
            return null;
        }
        String validatorName = validatorElement.getQualifiedName().toString();

        if (validatorElement.getModifiers().contains(Modifier.PRIVATE)
                || (validatorElement.getNestingKind() == NestingKind.MEMBER
                && !validatorElement.getModifiers().contains(Modifier.STATIC))) {
            error("Validator " + validatorName + " must be a top-level or static nested, non-private class",
                    field.element(), annotation);
            return null;
        }

        // The generated validator, in the package of the bean, creates it with new Validator().
        if (!isAccessibleFrom(validatorElement, currentPackage)) {
            error("Validator " + validatorName + " is not accessible from the generated validator in package "
                    + currentPackage + ": it must be public", field.element(), annotation);
            return null;
        }
        if (validatorElement.getModifiers().contains(Modifier.ABSTRACT)) {
            error("Validator " + validatorName + " is abstract and cannot be created", field.element(), annotation);
            return null;
        }
        boolean samePackage = packageOf(validatorElement).equals(currentPackage);
        boolean constructible = ElementFilter.constructorsIn(validatorElement.getEnclosedElements()).stream()
                .anyMatch(constructor -> constructor.getParameters().isEmpty()
                        && (constructor.getModifiers().contains(Modifier.PUBLIC)
                        || (samePackage && !constructor.getModifiers().contains(Modifier.PRIVATE))));
        if (!constructible) {
            error("Validator " + validatorName + " needs an accessible constructor without parameters",
                    field.element(), annotation);
            return null;
        }

        List<ExecutableElement> methods = ElementFilter.methodsIn(
                env().getElementUtils().getAllMembers(validatorElement));
        Boolean usesContext = selectIsValid(field, annotation, validatorName, methods);
        if (usesContext == null) {
            return null;
        }

        List<String> initParamNames = findInitializeParams(field, annotation, annotationType,
                validatorElement, methods);
        if (initParamNames == null) {
            return null;
        }

        String pkg = env().getElementUtils().getPackageOf(validatorElement).getQualifiedName().toString();
        String nameInPackage = pkg.isEmpty() ? validatorName : validatorName.substring(pkg.length() + 1);
        return new ConstraintValidatorRegistry.ConstraintMapping(
                nameInPackage, pkg, usesContext, initParamNames.toArray(new String[0]));
    }

    /**
     * Picks how the generated code calls the validator for this field: {@code isValid(value)}
     * (false) is preferred, then the standard {@code isValid(value, context)} (true). The value
     * parameter must accept the field type. Returns null after reporting when neither fits.
     */
    private Boolean selectIsValid(Subject field, AnnotationMirror annotation,
                                  String validatorName, List<ExecutableElement> methods) {
        Types types = env().getTypeUtils();
        TypeElement contextElement = env().getElementUtils()
                .getTypeElement(AnnotationSupport.CONSTRAINT_VALIDATOR_CONTEXT);
        TypeMirror fieldType = field.type();
        boolean contextFits = false;
        List<String> rejected = new ArrayList<>();

        for (ExecutableElement method : methods) {
            if (!method.getSimpleName().contentEquals("isValid")
                    || method.getModifiers().contains(Modifier.STATIC)
                    || method.getModifiers().contains(Modifier.PRIVATE)
                    || ((TypeElement) method.getEnclosingElement()).getQualifiedName()
                    .contentEquals(AnnotationSupport.CONSTRAINT_VALIDATOR)) {
                continue;
            }
            List<? extends VariableElement> parameters = method.getParameters();
            boolean withContext = parameters.size() == 2 && contextElement != null
                    && types.isSameType(types.erasure(parameters.get(1).asType()), types.erasure(contextElement.asType()));
            if (parameters.size() != 1 && !withContext) {
                continue;
            }
            TypeMirror valueType = types.erasure(parameters.get(0).asType());
            if (!types.isAssignable(fieldType, valueType)) {
                rejected.add(AnnotationSupport.display(valueType));
            } else if (!withContext) {
                return false;
            } else {
                contextFits = true;
            }
        }
        if (contextFits) {
            return true;
        }
        error(rejected.isEmpty()
                        ? "Validator " + validatorName + " declares neither isValid(value) nor"
                        + " isValid(value, ConstraintValidatorContext)"
                        : "Validator " + validatorName + " cannot validate " + field.description()
                        + " of type " + AnnotationSupport.display(fieldType) + ": its isValid accepts " + String.join(", ", rejected),
                field.element(), annotation);
        return null;
    }

    /**
     * Parameter names of the validator's {@code initialize(...)}; each must name an attribute of
     * the constraint. Returns null (after reporting) when they cannot be matched.
     */
    private List<String> findInitializeParams(Subject field, AnnotationMirror annotation,
                                              TypeElement annotationType, TypeElement validatorElement,
                                              List<ExecutableElement> methods) {
        TypeElement annotationBase = env().getElementUtils().getTypeElement("java.lang.annotation.Annotation");
        ExecutableElement initialize = null;
        boolean annotationInitialize = false;

        for (ExecutableElement method : methods) {
            if (!method.getSimpleName().contentEquals("initialize") || method.getParameters().isEmpty()) {
                continue;
            }
            boolean takesAnnotation = method.getParameters().size() == 1 && annotationBase != null
                    && env().getTypeUtils().isAssignable(
                    method.getParameters().get(0).asType(), annotationBase.asType());
            if (takesAnnotation) {
                // ConstraintValidator's own default initialize(A) is a no-op and harmless.
                Element owner = method.getEnclosingElement();
                if (!((TypeElement) owner).getQualifiedName().contentEquals("jakarta.validation.ConstraintValidator")) {
                    annotationInitialize = true;
                }
            } else if (initialize == null) {
                initialize = method;
            }
        }

        String validatorName = validatorElement.getQualifiedName().toString();
        if (initialize == null) {
            if (annotationInitialize) {
                error("Validator " + validatorName + " overrides initialize(Annotation), which is"
                        + " never called (annotation instances are not available at runtime);"
                        + " declare initialize(...) with parameters named after the attributes of @"
                        + annotationType.getSimpleName() + " instead", field.element(), annotation);
                return null;
            }
            return Collections.emptyList();
        }

        List<String> names = new ArrayList<>();
        for (VariableElement parameter : initialize.getParameters()) {
            String name = parameter.getSimpleName().toString();
            if (!annotations.hasAttribute(annotationType, name)) {
                error("Parameter '" + name + "' of " + validatorName + ".initialize(...) does not"
                        + " match any attribute of @" + annotationType.getSimpleName()
                        + " (a validator from a library must be compiled with -parameters)",
                        field.element(), annotation);
                return null;
            }
            names.add(name);
        }
        return names;
    }

    /**
     * Groups that activate a constraint. No groups means {@code Default}; an explicit Default
     * is kept. Validating a group also validates the groups it extends, so every known
     * interface extending a declared group activates the constraint too. Without reflection
     * the hierarchy can only be read at compile time: interfaces from other compilations that
     * extend a group are not seen (see {@link AptContext#getKnownInterfaces()}).
     */
    @SuppressWarnings("unchecked")
    private List<String> extractGroups(AnnotationMirror annotation) {
        AnnotationValue groupsValue = annotations.value(annotation, "groups");
        List<TypeMirror> declared = new ArrayList<>();
        if (groupsValue != null) {
            for (AnnotationValue group : (List<? extends AnnotationValue>) groupsValue.getValue()) {
                declared.add((TypeMirror) group.getValue());
            }
        }
        if (declared.isEmpty()) {
            declared.add(env().getElementUtils().getTypeElement(AnnotationSupport.DEFAULT_GROUP).asType());
        }

        Types types = env().getTypeUtils();
        Set<String> groups = new LinkedHashSet<>();
        for (TypeMirror group : declared) {
            groups.add(types.erasure(group).toString());
            for (TypeElement known : context.getKnownInterfaces()) {
                if (!types.isSameType(types.erasure(known.asType()), types.erasure(group))
                        && types.isSubtype(types.erasure(known.asType()), types.erasure(group))
                        && isAccessibleFrom(known, currentPackage)) {
                    groups.add(known.getQualifiedName().toString());
                }
            }
        }
        return new ArrayList<>(groups);
    }

    // ---------------------------------------------------------------- helpers

    private static boolean hasAnnotation(Element element, String annotationName) {
        for (AnnotationMirror annotation : element.getAnnotationMirrors()) {
            if (AnnotationSupport.nameOf(annotation).equals(annotationName)) {
                return true;
            }
        }
        return false;
    }

    private String packageOf(Element element) {
        return env().getElementUtils().getPackageOf(element).getQualifiedName().toString();
    }

    /** Whether generated code in {@code pkg} can name {@code type}. */
    private boolean isAccessibleFrom(TypeElement type, String pkg) {
        boolean samePackage = packageOf(type).equals(pkg);
        for (Element e = type; e instanceof TypeElement; e = e.getEnclosingElement()) {
            Set<Modifier> modifiers = e.getModifiers();
            if (modifiers.contains(Modifier.PRIVATE) || (!samePackage && !modifiers.contains(Modifier.PUBLIC))) {
                return false;
            }
        }
        return true;
    }

    private boolean hasValidAnnotation(Element element) {
        for (AnnotationMirror am : AnnotationSupport.annotationsOf(element)) {
            if (annotations.isValid(am)) {
                return true;
            }
        }
        return false;
    }

    private ExecutableElement findGetter(TypeElement type, String fieldName) {
        String capitalized = Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
        String getName = "get" + capitalized;
        String isName = "is" + capitalized;

        // getAllMembers: the getter may be inherited, and an override in the bean wins.
        for (ExecutableElement method : ElementFilter.methodsIn(env().getElementUtils().getAllMembers(type))) {
            if (!method.getParameters().isEmpty()) continue;
            if (method.getModifiers().contains(Modifier.STATIC)) continue;

            String methodName = method.getSimpleName().toString();
            if (methodName.equals(getName) || methodName.equals(isName)) {
                return method;
            }
        }
        if (type.getKind() == ElementKind.RECORD) {
            for (ExecutableElement method : ElementFilter.methodsIn(type.getEnclosedElements())) {
                if (method.getParameters().isEmpty() && method.getSimpleName().contentEquals(fieldName)) {
                    return method;
                }
            }
        }
        return null;
    }

    /**
     * A component accessor whose annotations all come from the record component. Constraints do
     * not target record components, so javac copies them to the component's field and accessor:
     * the field is what gets validated.
     */
    private static boolean isPropagatedAccessor(TypeElement record, ExecutableElement method) {
        for (javax.lang.model.element.RecordComponentElement component : record.getRecordComponents()) {
            if (!method.equals(component.getAccessor())) {
                continue;
            }
            java.util.Set<String> onField = new HashSet<>();
            for (VariableElement field : ElementFilter.fieldsIn(record.getEnclosedElements())) {
                if (field.getSimpleName().equals(component.getSimpleName())) {
                    for (AnnotationMirror annotation : AnnotationSupport.annotationsOf(field)) {
                        onField.add(AnnotationSupport.nameOf(annotation));
                    }
                }
            }
            for (AnnotationMirror annotation : AnnotationSupport.annotationsOf(method)) {
                if (!onField.contains(AnnotationSupport.nameOf(annotation))) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    private boolean isExplicit(Element element) {
        return env().getElementUtils().getOrigin(element) == javax.lang.model.util.Elements.Origin.EXPLICIT;
    }

    /**
     * A getter in the sense of the specification: no parameters, and named {@code getX} with a
     * result, or {@code isX} returning {@code boolean}. Its constraints are property constraints.
     */
    static boolean isGetter(ExecutableElement method) {
        if (method.getKind() != ElementKind.METHOD || !method.getParameters().isEmpty()) {
            return false;
        }
        String name = method.getSimpleName().toString();
        TypeKind result = method.getReturnType().getKind();
        return (name.length() > 3 && name.startsWith("get") && result != TypeKind.VOID)
                || (name.length() > 2 && name.startsWith("is") && result == TypeKind.BOOLEAN);
    }

    // ---------------------------------------------------------------- for ExecutableValidation

    /** Starts checking members of {@code bean} outside {@link #generate}: no errors so far. */
    void begin(TypeElement bean) {
        errors = 0;
        currentPackage = packageOf(bean);
    }

    /** The errors reported since {@link #begin}. */
    int errorCount() {
        return errors;
    }

    /** The constraints declared on a parameter or a method (its return value). */
    List<ConstraintInfo> constraintsOf(Subject subject) {
        // The declared type: the type of the member in the bean may have lost its annotations.
        TypeMirror declared = subject.element() instanceof ExecutableElement method
                ? method.getReturnType() : subject.element().asType();
        checkContainerElements(subject, declared, true);
        return extractConstraints(subject);
    }

    /** How a {@code @Valid} parameter or return value is traversed; null after reporting. */
    Cascade cascadeOf(Subject subject) {
        return cascadeTarget(subject, true);
    }

    boolean hasValid(Element element) {
        return hasValidAnnotation(element);
    }

    boolean validatorExists(TypeElement bean) {
        return env().getElementUtils().getTypeElement(AnnotationSupport.validatorQualifiedName(bean)) != null;
    }

    private static String annotationDisplayName(AnnotationMirror container) {
        Element type = container.getAnnotationType().asElement();
        Element enclosing = type.getEnclosingElement();
        return enclosing instanceof TypeElement
                ? enclosing.getSimpleName() + "." + type.getSimpleName()
                : type.getSimpleName().toString();
    }

    /** Java source literal for an attribute value, or null for values that cannot be passed (arrays). */
    private String formatAsJavaLiteral(AnnotationValue value) {
        Object v = value.getValue();
        if (v instanceof String s) {
            return "\"" + escapeJavaString(s) + "\"";
        } else if (v instanceof Character c) {
            return c == '\'' ? "'\\''" : "'" + escapeJavaString(String.valueOf(c)) + "'";
        } else if (v instanceof Long) {
            return v + "L";
        } else if (v instanceof Double d) {
            if (d.isNaN()) return "Double.NaN";
            if (d.isInfinite()) return d > 0 ? "Double.POSITIVE_INFINITY" : "Double.NEGATIVE_INFINITY";
            return v + "D";
        } else if (v instanceof Float f) {
            if (f.isNaN()) return "Float.NaN";
            if (f.isInfinite()) return f > 0 ? "Float.POSITIVE_INFINITY" : "Float.NEGATIVE_INFINITY";
            return v + "F";
        } else if (v instanceof Byte) {
            return "(byte) " + v;
        } else if (v instanceof Short) {
            return "(short) " + v;
        } else if (v instanceof Integer || v instanceof Boolean) {
            return v.toString();
        } else if (v instanceof VariableElement enumConstant) {
            return ((TypeElement) enumConstant.getEnclosingElement()).getQualifiedName()
                    + "." + enumConstant.getSimpleName();
        } else if (v instanceof TypeMirror type) {
            return env().getTypeUtils().erasure(type) + ".class";
        }
        return null;
    }

    static String escapeJavaString(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private void error(String message, Element element) {
        errors++;
        env().getMessager().printMessage(Diagnostic.Kind.ERROR, message, element);
    }

    private void error(String message, Element element, AnnotationMirror annotation) {
        errors++;
        env().getMessager().printMessage(Diagnostic.Kind.ERROR, message, element, annotation);
    }

    private ProcessingEnvironment env() {
        return context.getProcessingEnv();
    }
}
