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

import com.google.auto.service.AutoService;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.tools.Diagnostic;
import java.util.*;

@AutoService(Processor.class)
@SupportedAnnotationTypes({
        "org.treblereel.gwt.jakarta.validation.Validatable",
        "org.treblereel.gwt.jakarta.validation.ValidatorFactory"
})
@SupportedSourceVersion(SourceVersion.RELEASE_21)
public class ValidationProcessor extends AbstractProcessor {

    private AptContext context;
    private ValidatableGenerator validatableGenerator;
    private ValidatorFactoryGenerator factoryGenerator;

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        this.context = new AptContext(processingEnv);
        this.validatableGenerator = new ValidatableGenerator(context);
        this.factoryGenerator = new ValidatorFactoryGenerator(context);
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        if (roundEnv.processingOver()) return false;

        context.setRoundEnvironment(roundEnv);

        Set<TypeElement> validatableBeans = new LinkedHashSet<>();

        for (Element element : roundEnv.getElementsAnnotatedWith(
                processingEnv.getElementUtils().getTypeElement(
                        "org.treblereel.gwt.jakarta.validation.Validatable"))) {
            if (element.getKind() != ElementKind.CLASS) {
                processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
                        "@Validatable can only be applied to classes", element);
                continue;
            }
            validatableBeans.add((TypeElement) element);
        }

        Set<TypeElement> allBeans = new LinkedHashSet<>(validatableBeans);
        Set<String> processed = new HashSet<>();
        Queue<TypeElement> queue = new LinkedList<>(validatableBeans);

        while (!queue.isEmpty()) {
            TypeElement current = queue.poll();
            String fqn = current.getQualifiedName().toString();
            if (processed.contains(fqn)) continue;
            processed.add(fqn);

            for (TypeElement cascaded : validatableGenerator.collectCascadedTypes(current)) {
                if (!processed.contains(cascaded.getQualifiedName().toString())) {
                    allBeans.add(cascaded);
                    queue.add(cascaded);
                }
            }
        }

        for (TypeElement bean : allBeans) {
            validatableGenerator.generate(bean);
        }

        for (Element element : roundEnv.getElementsAnnotatedWith(
                processingEnv.getElementUtils().getTypeElement(
                        "org.treblereel.gwt.jakarta.validation.ValidatorFactory"))) {
            if (element.getKind() != ElementKind.INTERFACE) {
                processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
                        "@ValidatorFactory can only be applied to interfaces", element);
                continue;
            }
            factoryGenerator.generate((TypeElement) element, validatableBeans);
        }

        return false;
    }
}