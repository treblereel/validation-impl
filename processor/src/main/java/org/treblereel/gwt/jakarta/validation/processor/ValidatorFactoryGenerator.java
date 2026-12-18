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
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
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

        if (factoryElement.getNestingKind() != javax.lang.model.element.NestingKind.TOP_LEVEL) {
            context.getProcessingEnv().getMessager().printMessage(Diagnostic.Kind.ERROR,
                    "Nested @ValidatorFactory interfaces are not supported yet; move '"
                            + factoryName + "' to a top-level interface", factoryElement);
            return;
        }

        try {
            // instanceof checks are tried in order: a subclass must come before its superclass,
            // otherwise it would be validated by the superclass validator only.
            List<TypeElement> ordered = new ArrayList<>(validatableBeans);
            ordered.sort(Comparator.comparingInt(ValidatorFactoryGenerator::depth).reversed());

            List<Map<String, String>> beans = new ArrayList<>();
            for (TypeElement bean : ordered) {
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

    /** Number of superclasses above the type. */
    private static int depth(TypeElement type) {
        int depth = 0;
        TypeMirror superType = type.getSuperclass();
        while (superType.getKind() == TypeKind.DECLARED) {
            depth++;
            superType = ((TypeElement) ((DeclaredType) superType).asElement()).getSuperclass();
        }
        return depth;
    }
}