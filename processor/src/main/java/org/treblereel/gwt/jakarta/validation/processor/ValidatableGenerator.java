package org.treblereel.gwt.jakarta.validation.processor;

import freemarker.template.Configuration;
import freemarker.template.Template;

import javax.annotation.processing.Filer;
import javax.lang.model.element.*;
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
        if (beanInfo.getProperties().isEmpty()) return;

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
            if (constraints.isEmpty()) continue;

            String fieldName = field.getSimpleName().toString();
            String getterName = findGetter(element, fieldName, field.asType());

            if (getterName == null) {
                context.getProcessingEnv().getMessager().printMessage(
                        Diagnostic.Kind.ERROR,
                        "No getter found for constrained field '" + fieldName + "'", field);
                continue;
            }

            properties.add(new PropertyInfo(fieldName, getterName,
                    field.asType().toString(), constraints));
        }

        return new BeanInfo(element, packageName, simpleName, properties);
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

            if (mapping == null) continue;

            String messageTemplate = getAnnotationValue(annotation, "message",
                    "{" + annotationName + ".message}");

            List<String> initArgs = new ArrayList<>();
            for (String paramName : mapping.initParameterNames) {
                AnnotationValue value = getAnnotationElementValue(annotation, paramName);
                if (value != null) {
                    initArgs.add(formatAsJavaLiteral(value));
                }
            }

            constraints.add(new ConstraintInfo(
                    mapping.validatorSimpleName, mapping.validatorPackage,
                    escapeJavaString(messageTemplate), initArgs));
        }

        return constraints;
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
