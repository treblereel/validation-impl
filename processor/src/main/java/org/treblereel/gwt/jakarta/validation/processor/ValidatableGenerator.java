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
import javax.lang.model.element.*;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import java.io.Writer;
import java.util.*;

public class ValidatableGenerator {

    private final AptContext context;
    private final Configuration freemarkerConfig;

    public ValidatableGenerator(AptContext context) {
        this.context = context;
        this.freemarkerConfig = new Configuration(Configuration.VERSION_2_3_30);
        this.freemarkerConfig.setClassLoaderForTemplateLoading(
                getClass().getClassLoader(), "templates");
    }

    public void generate(TypeElement beanElement) {
        BeanInfo beanInfo = buildBeanInfo(beanElement);

        try {
            Map<String, Object> model = new HashMap<>();
            model.put("packageName", beanInfo.getPackageName());
            model.put("beanName", beanInfo.getSimpleName());
            model.put("properties", beanInfo.getProperties());

            String validatorName = beanInfo.getSimpleName() + "Validator";
            String qualifiedName = beanInfo.getPackageName().isEmpty()
                    ? validatorName
                    : beanInfo.getPackageName() + "." + validatorName;

            Filer filer = context.getProcessingEnv().getFiler();
            JavaFileObject sourceFile = filer.createSourceFile(qualifiedName, beanElement);
            Template template = freemarkerConfig.getTemplate("validator.ftl");

            try (Writer writer = sourceFile.openWriter()) {
                template.process(model, writer);
            }
        } catch (Exception e) {
            context.getProcessingEnv().getMessager().printMessage(
                    Diagnostic.Kind.ERROR,
                    "Failed to generate validator: " + e.getMessage(), beanElement);
        }
    }

    BeanInfo buildBeanInfo(TypeElement element) {
        String packageName = context.getProcessingEnv().getElementUtils()
                .getPackageOf(element).getQualifiedName().toString();
        String simpleName = element.getSimpleName().toString();

        List<PropertyInfo> properties = new ArrayList<>();

        for (Element enclosed : element.getEnclosedElements()) {
            if (enclosed.getKind() != ElementKind.FIELD) continue;
            VariableElement field = (VariableElement) enclosed;

            List<ConstraintInfo> constraints = extractConstraints(field);
            boolean cascaded = hasValidAnnotation(field);

            if (constraints.isEmpty() && !cascaded) continue;

            String fieldName = field.getSimpleName().toString();
            String getterName = findGetter(element, fieldName, field.asType());

            if (getterName == null) {
                context.getProcessingEnv().getMessager().printMessage(
                        Diagnostic.Kind.ERROR,
                        "No getter found for constrained field '" + fieldName + "'", field);
                continue;
            }

            String cascadedValidatorFqn = null;
            if (cascaded) {
                TypeElement fieldTypeElement = asTypeElement(field.asType());
                if (fieldTypeElement != null) {
                    String pkg = context.getProcessingEnv().getElementUtils()
                            .getPackageOf(fieldTypeElement).getQualifiedName().toString();
                    String simple = fieldTypeElement.getSimpleName().toString();
                    cascadedValidatorFqn = pkg.isEmpty()
                            ? simple + "Validator"
                            : pkg + "." + simple + "Validator";
                }
            }

            String returnType;
            if (cascaded) {
                TypeElement fieldTypeElement = asTypeElement(field.asType());
                returnType = fieldTypeElement != null
                        ? fieldTypeElement.getQualifiedName().toString()
                        : field.asType().toString();
            } else {
                returnType = field.asType().toString();
            }

            properties.add(new PropertyInfo(fieldName, getterName,
                    returnType, constraints, cascaded, cascadedValidatorFqn));
        }

        return new BeanInfo(element, packageName, simpleName, properties);
    }

    Set<TypeElement> collectCascadedTypes(TypeElement element) {
        Set<TypeElement> result = new LinkedHashSet<>();
        for (Element enclosed : element.getEnclosedElements()) {
            if (enclosed.getKind() != ElementKind.FIELD) continue;
            if (hasValidAnnotation(enclosed)) {
                TypeElement fieldType = asTypeElement(enclosed.asType());
                if (fieldType != null) {
                    result.add(fieldType);
                }
            }
        }
        return result;
    }

    private boolean hasValidAnnotation(Element element) {
        for (AnnotationMirror am : element.getAnnotationMirrors()) {
            if (am.getAnnotationType().toString().equals("jakarta.validation.Valid")) {
                return true;
            }
        }
        return false;
    }

    private TypeElement asTypeElement(TypeMirror typeMirror) {
        if (typeMirror.getKind() != TypeKind.DECLARED) return null;
        Element element = ((DeclaredType) typeMirror).asElement();
        if (element.getKind() == ElementKind.CLASS) {
            return (TypeElement) element;
        }
        return null;
    }

    private String findGetter(TypeElement type, String fieldName, TypeMirror fieldType) {
        String capitalized = Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
        String getName = "get" + capitalized;
        String isName = "is" + capitalized;

        for (Element enclosed : type.getEnclosedElements()) {
            if (enclosed.getKind() != ElementKind.METHOD) continue;
            ExecutableElement method = (ExecutableElement) enclosed;
            if (!method.getParameters().isEmpty()) continue;
            if (method.getModifiers().contains(Modifier.STATIC)) continue;

            String methodName = method.getSimpleName().toString();
            if (methodName.equals(getName) || methodName.equals(isName)) {
                return methodName;
            }
        }
        return null;
    }

    private List<ConstraintInfo> extractConstraints(Element element) {
        List<ConstraintInfo> constraints = new ArrayList<>();

        for (AnnotationMirror annotation : element.getAnnotationMirrors()) {
            String annotationName = annotation.getAnnotationType().toString();
            ConstraintValidatorRegistry.ConstraintMapping mapping =
                    ConstraintValidatorRegistry.getMapping(annotationName);

            if (mapping == null) {
                mapping = discoverCustomValidator(annotation);
                if (mapping == null) continue;
            }

            String messageTemplate = getAnnotationValue(annotation, "message",
                    "{" + annotationName + ".message}");

            Map<String, String> rawParams = new HashMap<>();
            List<String> initArgs = new ArrayList<>();
            for (String paramName : mapping.initParameterNames) {
                AnnotationValue value = getAnnotationElementValue(annotation, paramName);
                if (value != null) {
                    initArgs.add(formatAsJavaLiteral(value));
                    rawParams.put(paramName, value.getValue().toString());
                }
            }

            String message;
            boolean isDefaultTemplate = messageTemplate.startsWith("{") && messageTemplate.endsWith("}");
            if (isDefaultTemplate) {
                message = DefaultConstraintMessages.resolve(annotationName, rawParams);
            } else {
                message = messageTemplate;
            }

            List<String> groups = extractGroups(annotation);

            constraints.add(new ConstraintInfo(
                    mapping.validatorSimpleName, mapping.validatorPackage,
                    escapeJavaString(message), escapeJavaString(messageTemplate),
                    initArgs, groups));
        }

        return constraints;
    }

    private ConstraintValidatorRegistry.ConstraintMapping discoverCustomValidator(
            AnnotationMirror annotation) {
        TypeElement annotationType = (TypeElement) annotation.getAnnotationType().asElement();

        AnnotationMirror constraintMeta = null;
        for (AnnotationMirror meta : annotationType.getAnnotationMirrors()) {
            if (meta.getAnnotationType().toString().equals("jakarta.validation.Constraint")) {
                constraintMeta = meta;
                break;
            }
        }
        if (constraintMeta == null) return null;

        AnnotationValue validatedByValue = getAnnotationElementValue(constraintMeta, "validatedBy");
        if (validatedByValue == null) return null;

        @SuppressWarnings("unchecked")
        List<? extends AnnotationValue> validators =
                (List<? extends AnnotationValue>) validatedByValue.getValue();
        if (validators.isEmpty()) return null;

        TypeMirror validatorType = (TypeMirror) validators.get(0).getValue();
        TypeElement validatorElement = (TypeElement) context.getProcessingEnv()
                .getTypeUtils().asElement(validatorType);
        if (validatorElement == null) return null;

        String validatorSimpleName = validatorElement.getSimpleName().toString();
        String validatorPackage = context.getProcessingEnv().getElementUtils()
                .getPackageOf(validatorElement).getQualifiedName().toString();

        List<String> initParamNames = findInitializeParams(validatorElement);

        return new ConstraintValidatorRegistry.ConstraintMapping(
                validatorSimpleName, validatorPackage,
                initParamNames.toArray(new String[0]));
    }

    private List<String> findInitializeParams(TypeElement validatorElement) {
        TypeElement annotationTypeElement = context.getProcessingEnv().getElementUtils()
                .getTypeElement("java.lang.annotation.Annotation");
        TypeMirror annotationTypeMirror = annotationTypeElement != null
                ? annotationTypeElement.asType() : null;

        for (Element enclosed : validatorElement.getEnclosedElements()) {
            if (enclosed.getKind() != ElementKind.METHOD) continue;
            ExecutableElement method = (ExecutableElement) enclosed;
            if (!method.getSimpleName().toString().equals("initialize")) continue;
            if (method.getParameters().isEmpty()) continue;

            if (method.getParameters().size() == 1 && annotationTypeMirror != null) {
                TypeMirror paramType = method.getParameters().get(0).asType();
                if (context.getProcessingEnv().getTypeUtils()
                        .isSubtype(paramType, annotationTypeMirror)) {
                    continue;
                }
            }

            List<String> paramNames = new ArrayList<>();
            for (VariableElement param : method.getParameters()) {
                paramNames.add(param.getSimpleName().toString());
            }
            return paramNames;
        }
        return Collections.emptyList();
    }

    @SuppressWarnings("unchecked")
    private List<String> extractGroups(AnnotationMirror annotation) {
        AnnotationValue groupsValue = getAnnotationElementValue(annotation, "groups");
        if (groupsValue == null) return Collections.emptyList();

        List<? extends AnnotationValue> groupList =
                (List<? extends AnnotationValue>) groupsValue.getValue();
        if (groupList.isEmpty()) return Collections.emptyList();

        List<String> groups = new ArrayList<>();
        for (AnnotationValue gv : groupList) {
            TypeMirror groupType = (TypeMirror) gv.getValue();
            String fqn = groupType.toString();
            if (!"jakarta.validation.groups.Default".equals(fqn)) {
                groups.add(fqn);
            }
        }
        return groups;
    }

    private String getAnnotationValue(AnnotationMirror annotation, String key,
                                       String defaultValue) {
        AnnotationValue value = getAnnotationElementValue(annotation, key);
        if (value == null) return defaultValue;
        Object v = value.getValue();
        return v instanceof String ? (String) v : defaultValue;
    }

    private AnnotationValue getAnnotationElementValue(AnnotationMirror annotation, String key) {
        for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry :
                context.getProcessingEnv().getElementUtils()
                        .getElementValuesWithDefaults(annotation).entrySet()) {
            if (entry.getKey().getSimpleName().toString().equals(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String formatAsJavaLiteral(AnnotationValue value) {
        Object v = value.getValue();
        if (v instanceof String) {
            return "\"" + escapeJavaString((String) v) + "\"";
        } else if (v instanceof Boolean) {
            return v.toString();
        } else if (v instanceof Long) {
            return v + "L";
        } else if (v instanceof Integer) {
            return v.toString();
        } else if (v instanceof Double) {
            return v + "D";
        } else if (v instanceof Float) {
            return v + "F";
        }
        return v.toString();
    }

    private String escapeJavaString(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}