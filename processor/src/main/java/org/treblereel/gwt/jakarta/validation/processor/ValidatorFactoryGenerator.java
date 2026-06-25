package org.treblereel.gwt.jakarta.validation.processor;

import freemarker.template.Configuration;
import freemarker.template.Template;

import javax.annotation.processing.Filer;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import java.io.Writer;
import java.util.*;

public class ValidatorFactoryGenerator {

    private final AptContext context;
    private final Configuration freemarkerConfig;

    public ValidatorFactoryGenerator(AptContext context) {
        this.context = context;
        this.freemarkerConfig = new Configuration(Configuration.VERSION_2_3_30);
        this.freemarkerConfig.setClassLoaderForTemplateLoading(
                getClass().getClassLoader(), "templates");
    }

    public void generate(TypeElement factoryElement, Set<TypeElement> validatableBeans) {
        String packageName = context.getProcessingEnv().getElementUtils()
                .getPackageOf(factoryElement).getQualifiedName().toString();
        String factoryName = factoryElement.getSimpleName().toString();
        String qualifiedName = packageName.isEmpty()
                ? factoryName + "Impl"
                : packageName + "." + factoryName + "Impl";

        try {
            List<Map<String, String>> beans = new ArrayList<>();
            for (TypeElement bean : validatableBeans) {
                Map<String, String> beanModel = new HashMap<>();
                beanModel.put("qualifiedName", bean.getQualifiedName().toString());
                beanModel.put("validatorQualifiedName",
                        bean.getQualifiedName().toString() + "Validator");
                beans.add(beanModel);
            }

            Map<String, Object> model = new HashMap<>();
            model.put("packageName", packageName);
            model.put("factoryName", factoryName);
            model.put("beans", beans);

            Filer filer = context.getProcessingEnv().getFiler();
            JavaFileObject sourceFile = filer.createSourceFile(qualifiedName, factoryElement);
            Template template = freemarkerConfig.getTemplate("factory.ftl");

            try (Writer writer = sourceFile.openWriter()) {
                template.process(model, writer);
            }
        } catch (Exception e) {
            context.getProcessingEnv().getMessager().printMessage(
                    Diagnostic.Kind.ERROR,
                    "Failed to generate validator factory: " + e.getMessage(), factoryElement);
        }
    }
}
