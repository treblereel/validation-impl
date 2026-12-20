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

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import java.io.Writer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Validation of method parameters and return values, for an integration that calls the methods
 * of its beans through generated code (such as the crysknife DI container): it asks which methods
 * are validated, records them with {@link #validatorFor} and emits the calls it gets back around
 * each call; {@link #writeValidators()} then writes one {@code <Bean>ExecutableValidator} per bean.
 * The bean validators a {@code @Valid} parameter cascades into are written by
 * {@link ValidationProcessor}, which runs in the same compilation.
 */
public final class ExecutableValidation {

    private static final String SUPPORTED_VALIDATION_TARGET =
            "jakarta.validation.constraintvalidation.SupportedValidationTarget";

    private final ProcessingEnvironment env;
    private final AnnotationSupport annotations;
    private final BeanValidatorGenerator generator;
    private final boolean userMessages;
    private final Configuration freemarker;
    private final Map<TypeElement, List<MethodInfo>> methods = new LinkedHashMap<>();
    private final Set<String> written = new HashSet<>();
    private final Set<TypeElement> checked = new HashSet<>();

    public ExecutableValidation(ProcessingEnvironment env) {
        this.env = env;
        AptContext context = new AptContext(env);
        context.setUserMessages(MessagesFile.read(env));
        this.userMessages = !context.getUserMessages().isEmpty();
        this.annotations = new AnnotationSupport(env);
        this.generator = new BeanValidatorGenerator(context);
        this.freemarker = new Configuration(Configuration.VERSION_2_3_30);
        this.freemarker.setClassLoaderForTemplateLoading(getClass().getClassLoader(), "templates");
    }

    /**
     * Whether calls of {@code method}, a method of {@code bean}, are validated: it is an instance
     * method but not a getter, and it, one of its parameters, or the same method in a supertype
     * declares a constraint or {@code @Valid}. The first question about a bean also reports its
     * constraints this implementation does not validate, such as those on constructor parameters.
     */
    public boolean isValidated(TypeElement bean, ExecutableElement method) {
        if (checked.add(bean)) {
            checkConstructors(bean);
        }
        if (method.getKind() != ElementKind.METHOD || method.getModifiers().contains(Modifier.STATIC)
                || method.getModifiers().contains(Modifier.PRIVATE) || BeanValidatorGenerator.isGetter(method)) {
            return false;
        }
        for (ExecutableElement declaration : declarations(bean, method)) {
            if (annotations.hasConstraintOrValid(declaration)
                    || annotations.hasConstraintInType(declaration.getReturnType())) {
                return true;
            }
            for (VariableElement parameter : declaration.getParameters()) {
                if (annotations.hasConstraintOrValid(parameter) || annotations.hasConstraintInType(parameter.asType())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Records a validated method of {@code bean} and returns the calls that validate it; empty
     * after reporting why it cannot be validated.
     */
    public Optional<MethodValidatorCalls> validatorFor(TypeElement bean, ExecutableElement method) {
        List<ExecutableElement> declarations = declarations(bean, method);
        generator.begin(bean);
        if (!checkDeclarations(bean, method, declarations)) {
            return Optional.empty();
        }

        ExecutableType member = (ExecutableType) types().asMemberOf((DeclaredType) bean.asType(), method);
        List<String> parameterClasses = new ArrayList<>();
        List<ValueInfo> parameters = new ArrayList<>();
        String pkg = AnnotationSupport.packageOf(bean);
        for (int i = 0; i < method.getParameters().size(); i++) {
            TypeMirror type = member.getParameterTypes().get(i);
            if (!accessible(type, pkg)) {
                error("Type " + erased(type) + " of parameter '" + method.getParameters().get(i).getSimpleName()
                        + "' is not accessible from the generated validator in package " + pkg, where(bean, method));
                return Optional.empty();
            }
            parameterClasses.add(erased(type));
            parameters.add(parameter(declarations, i, method.getParameters().get(i).getSimpleName().toString(), type));
        }
        if (!accessible(member.getReturnType(), pkg)) {
            error("Type " + erased(member.getReturnType()) + " of the return value of '" + method.getSimpleName()
                    + "' is not accessible from the generated validator in package " + pkg, where(bean, method));
            return Optional.empty();
        }
        ValueInfo returnValue = member.getReturnType().getKind() == TypeKind.VOID
                ? null : returnValue(declarations, method.getSimpleName().toString(), member.getReturnType());

        if (generator.errorCount() > 0 || parameters.contains(null)
                || (returnValue == null && member.getReturnType().getKind() != TypeKind.VOID)) {
            return Optional.empty();
        }
        List<MethodInfo> ofBean = methods.computeIfAbsent(bean, b -> new ArrayList<>());
        MethodInfo info = new MethodInfo(method.getSimpleName().toString(), ofBean.size(),
                parameterClasses, parameters, returnValue);
        if (info.isValidated()) {
            ofBean.add(info);
        }
        return Optional.of(new MethodValidatorCalls(validatorQualifiedName(bean),
                info.getParametersMethod(), info.getReturnValueMethod()));
    }

    /** Writes the validators of the beans recorded since the last call. */
    public void writeValidators() {
        for (Map.Entry<TypeElement, List<MethodInfo>> entry : methods.entrySet()) {
            TypeElement bean = entry.getKey();
            String qualifiedName = validatorQualifiedName(bean);
            if (entry.getValue().isEmpty() || !written.add(qualifiedName)) {
                continue;
            }
            Map<String, Object> model = new HashMap<>();
            model.put("packageName", AnnotationSupport.packageOf(bean));
            model.put("beanType", erased(bean.asType()));
            model.put("validatorName", validatorSimpleName(bean));
            model.put("methods", entry.getValue());
            model.put("userMessages", userMessages);
            try {
                JavaFileObject file = env.getFiler().createSourceFile(qualifiedName, bean);
                Template template = freemarker.getTemplate("executable-validator.ftl");
                try (Writer writer = file.openWriter()) {
                    template.process(model, writer);
                }
            } catch (Exception e) {
                env.getMessager().printMessage(Diagnostic.Kind.ERROR,
                        "Failed to generate " + qualifiedName + ": " + e.getMessage(), bean);
            }
        }
    }

    // ---------------------------------------------------------------- declarations

    /**
     * The method followed by the methods of the supertypes of the bean it overrides: their
     * constraints apply to it.
     */
    private List<ExecutableElement> declarations(TypeElement bean, ExecutableElement method) {
        List<ExecutableElement> result = new ArrayList<>();
        result.add(method);
        Elements elements = env.getElementUtils();
        for (TypeElement type : supertypes(bean)) {
            for (ExecutableElement candidate : ElementFilter.methodsIn(type.getEnclosedElements())) {
                if (!candidate.equals(method) && candidate.getSimpleName().equals(method.getSimpleName())
                        && elements.overrides(method, candidate, bean)) {
                    result.add(candidate);
                }
            }
        }
        return result;
    }

    /** The superclasses and interfaces of the bean, without the bean and Object. */
    private Set<TypeElement> supertypes(TypeElement bean) {
        Set<TypeElement> result = new LinkedHashSet<>();
        Deque<TypeMirror> queue = new ArrayDeque<>(types().directSupertypes(bean.asType()));
        while (!queue.isEmpty()) {
            TypeMirror type = queue.poll();
            if (!(type instanceof DeclaredType declared)) {
                continue;
            }
            TypeElement element = (TypeElement) declared.asElement();
            if (element.getQualifiedName().contentEquals("java.lang.Object") || !result.add(element)) {
                continue;
            }
            queue.addAll(types().directSupertypes(type));
        }
        return result;
    }

    /**
     * The rules of the specification for constraints in a hierarchy (5.6.5): parameter
     * constraints only on the topmost declarations, {@code @Valid} on the return value once.
     */
    private boolean checkDeclarations(TypeElement bean, ExecutableElement method,
                                      List<ExecutableElement> declarations) {
        boolean valid = true;
        for (ExecutableElement declaration : declarations) {
            Element owner = declaration.getEnclosingElement();
            if (hasAnnotation(declaration, AnnotationSupport.VALIDATE_ON_EXECUTION)
                    || hasAnnotation(owner, AnnotationSupport.VALIDATE_ON_EXECUTION)) {
                error("@ValidateOnExecution is not supported yet", method);
                return false;
            }
        }
        for (ExecutableElement declaration : declarations) {
            ExecutableElement overridden = overridden(bean, declaration, declarations);
            if (overridden != null && declaration.getParameters().stream().anyMatch(annotations::hasConstraintOrValid)) {
                error("Parameter constraints must be declared on the overridden method " + name(overridden)
                        + ", not on " + name(declaration), where(bean, declaration));
                valid = false;
            }
        }
        for (ExecutableElement declaration : declarations) {
            for (AnnotationMirror annotation : AnnotationSupport.annotationsOf(declaration)) {
                if (!annotations.isConstraint(annotation)) {
                    continue;
                }
                if (isCrossParameter(annotation)) {
                    error("Cross-parameter constraints are not supported (@"
                            + AnnotationSupport.simpleNameOf(annotation) + " on " + name(declaration) + ")",
                            where(bean, declaration));
                    valid = false;
                } else if (declaration.getReturnType().getKind() == TypeKind.VOID) {
                    error("@" + AnnotationSupport.simpleNameOf(annotation) + " on void method "
                            + declaration.getSimpleName() + " has no return value to validate",
                            where(bean, declaration));
                    valid = false;
                }
            }
        }
        List<ExecutableElement> cascading = declarations.stream().filter(generator::hasValid).toList();
        if (cascading.size() > 1) {
            error("@Valid is already declared on the return value of " + name(cascading.get(cascading.size() - 1)),
                    where(bean, cascading.get(0)));
            valid = false;
        }
        return valid;
    }

    /**
     * A declaration among {@code declarations} that {@code declaration} overrides in the bean, or
     * null. The bean is the type in which the override holds: an implementation inherited from a
     * superclass implements an interface method only in a subclass that implements it.
     */
    private ExecutableElement overridden(TypeElement bean, ExecutableElement declaration,
                                         List<ExecutableElement> declarations) {
        for (ExecutableElement other : declarations) {
            if (!other.equals(declaration) && env.getElementUtils().overrides(declaration, other, bean)) {
                return other;
            }
        }
        return null;
    }

    /**
     * Constructor parameter constraints of a bean that is not validated as a bean (its own
     * validator reports them otherwise): they would be silently ignored.
     */
    private void checkConstructors(TypeElement bean) {
        if (annotations.isBean(bean)) {
            return;
        }
        for (ExecutableElement constructor : ElementFilter.constructorsIn(bean.getEnclosedElements())) {
            for (VariableElement parameter : constructor.getParameters()) {
                if (annotations.hasConstraintOrValid(parameter)) {
                    error("Constructor parameter constraints are not supported", parameter);
                }
            }
        }
    }

    /**
     * A constraint on the parameters as a whole: its validator declares
     * {@code @SupportedValidationTarget(PARAMETERS)}, or {@code validationAppliesTo} says so.
     */
    private boolean isCrossParameter(AnnotationMirror annotation) {
        AnnotationValue appliesTo = annotations.explicitValues(annotation).get("validationAppliesTo");
        if (appliesTo != null && appliesTo.getValue() instanceof VariableElement target) {
            return target.getSimpleName().contentEquals("PARAMETERS");
        }
        AnnotationMirror constraint = annotations.constraintMetaAnnotation(annotation);
        AnnotationValue validatedBy = constraint == null ? null : annotations.value(constraint, "validatedBy");
        if (validatedBy == null || !(validatedBy.getValue() instanceof List<?> validators)) {
            return false;
        }
        for (Object validator : validators) {
            Element type = types().asElement((TypeMirror) ((AnnotationValue) validator).getValue());
            for (AnnotationMirror meta : type == null ? List.<AnnotationMirror>of() : type.getAnnotationMirrors()) {
                if (AnnotationSupport.nameOf(meta).equals(SUPPORTED_VALIDATION_TARGET)
                        && String.valueOf(annotations.value(meta, "value")).contains("PARAMETERS")) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- values

    /** The parameter at {@code index}; null after reporting. */
    private ValueInfo parameter(List<ExecutableElement> declarations, int index, String name, TypeMirror type) {
        String description = "parameter '" + name + "'";
        List<ConstraintInfo> constraints = new ArrayList<>();
        VariableElement cascaded = null;
        for (ExecutableElement declaration : declarations) {
            VariableElement parameter = declaration.getParameters().get(index);
            constraints.addAll(generator.constraintsOf(new BeanValidatorGenerator.Subject(parameter, type, description)));
            if (cascaded == null && generator.hasValid(parameter)) {
                cascaded = parameter;
            }
        }
        return value(name, index, type, constraints, cascaded, description);
    }

    /** The return value; null after reporting. */
    private ValueInfo returnValue(List<ExecutableElement> declarations, String name, TypeMirror type) {
        String description = "return value of '" + name + "'";
        List<ConstraintInfo> constraints = new ArrayList<>();
        ExecutableElement cascaded = null;
        for (ExecutableElement declaration : declarations) {
            constraints.addAll(generator.constraintsOf(new BeanValidatorGenerator.Subject(declaration, type, description)));
            if (cascaded == null && generator.hasValid(declaration)) {
                cascaded = declaration;
            }
        }
        return value(name, 0, type, constraints, cascaded, description);
    }

    private ValueInfo value(String name, int index, TypeMirror type, List<ConstraintInfo> constraints,
                            Element cascaded, String description) {
        String kind = null;
        String validator = null;
        String elementType = null;
        if (cascaded != null) {
            BeanValidatorGenerator.Cascade cascade =
                    generator.cascadeOf(new BeanValidatorGenerator.Subject(cascaded, type, description));
            if (cascade == null) {
                return null;
            }
            Optional<String> target = cascadeValidator(cascade.target(), cascaded);
            if (target == null) {
                return null;
            }
            if (target.isPresent()) {
                kind = cascade.kind();
                validator = target.get();
                elementType = cascade.target().getQualifiedName().toString();
            }
        }
        return new ValueInfo(name, index, erased(type), constraints, kind, validator, elementType);
    }

    /**
     * The validator of a {@code @Valid} type: one that exists, or one {@link ValidationProcessor}
     * writes for a bean of this compilation. Empty when the type has nothing to validate; null
     * after reporting a type with constraints but no validator.
     */
    private Optional<String> cascadeValidator(TypeElement target, Element where) {
        String validator = AnnotationSupport.validatorQualifiedName(target);
        if (env.getElementUtils().getTypeElement(validator) != null) {
            return Optional.of(validator);
        }
        JavaFileObject file = env.getElementUtils().getFileObjectOf(target);
        boolean source = file != null && file.getKind() == JavaFileObject.Kind.SOURCE;
        if (source && annotations.isBean(target)) {
            return Optional.of(validator);
        }
        for (TypeElement type = target; type != null; type = superclass(type)) {
            if (annotations.isBean(type)) {
                error("@Valid type " + target.getQualifiedName() + " has no validator; compile it with"
                        + " validation-processor", where);
                return null;
            }
        }
        return Optional.empty();
    }

    // ---------------------------------------------------------------- helpers

    private static String validatorSimpleName(TypeElement bean) {
        String name = AnnotationSupport.validatorSimpleName(bean);
        return name.substring(0, name.length() - "Validator".length()) + "ExecutableValidator";
    }

    private static String validatorQualifiedName(TypeElement bean) {
        String pkg = AnnotationSupport.packageOf(bean);
        return pkg.isEmpty() ? validatorSimpleName(bean) : pkg + "." + validatorSimpleName(bean);
    }

    /**
     * The erased type as it is written in a class literal. {@code TypeMirror.toString()} would keep
     * type-use annotations, e.g. {@code java.lang.@NotBlank String}, which does not compile.
     */
    private String erased(TypeMirror type) {
        TypeMirror erased = types().erasure(type);
        if (erased.getKind() == TypeKind.ARRAY) {
            return erased(((ArrayType) erased).getComponentType()) + "[]";
        }
        if (erased.getKind() == TypeKind.DECLARED) {
            return ((TypeElement) ((DeclaredType) erased).asElement()).getQualifiedName().toString();
        }
        return erased.getKind().isPrimitive() ? erased.getKind().name().toLowerCase(Locale.ROOT) : erased.toString();
    }

    /**
     * Whether the generated validator, in package {@code pkg}, can name the erased type: neither
     * the type nor a type enclosing it is private, and each is public or in {@code pkg}.
     */
    private boolean accessible(TypeMirror type, String pkg) {
        TypeMirror erased = types().erasure(type);
        while (erased.getKind() == TypeKind.ARRAY) {
            erased = ((ArrayType) erased).getComponentType();
        }
        if (erased.getKind() != TypeKind.DECLARED) {
            return true;
        }
        for (Element e = ((DeclaredType) erased).asElement(); e instanceof TypeElement t; e = t.getEnclosingElement()) {
            Set<Modifier> modifiers = t.getModifiers();
            if (modifiers.contains(Modifier.PRIVATE)
                    || (!modifiers.contains(Modifier.PUBLIC) && !AnnotationSupport.packageOf(t).equals(pkg))) {
                return false;
            }
        }
        return true;
    }

    private static TypeElement superclass(TypeElement type) {
        TypeMirror superclass = type.getSuperclass();
        if (!(superclass instanceof DeclaredType declared)) {
            return null;
        }
        TypeElement element = (TypeElement) declared.asElement();
        return element.getQualifiedName().contentEquals("java.lang.Object") ? null : element;
    }

    private static String name(ExecutableElement method) {
        return method.getEnclosingElement().getSimpleName() + "." + method.getSimpleName();
    }

    /** A declaration of the bean, or the bean for an inherited one: its source may be elsewhere. */
    private static Element where(TypeElement bean, ExecutableElement declaration) {
        return declaration.getEnclosingElement().equals(bean) ? declaration : bean;
    }

    private static boolean hasAnnotation(Element element, String name) {
        for (AnnotationMirror annotation : element.getAnnotationMirrors()) {
            if (AnnotationSupport.nameOf(annotation).equals(name)) {
                return true;
            }
        }
        return false;
    }

    private void error(String message, Element element) {
        env.getMessager().printMessage(Diagnostic.Kind.ERROR, message, element);
    }

    private Types types() {
        return env.getTypeUtils();
    }
}
