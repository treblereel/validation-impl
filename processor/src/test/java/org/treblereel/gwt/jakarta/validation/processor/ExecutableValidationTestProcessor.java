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

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.ElementFilter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Drives {@link ExecutableValidation} as an integration would: every method of a class annotated
 * {@code @t.Svc} that {@link ExecutableValidation#isValidated} is recorded, then the validators
 * are written. The calls the integration would emit are kept in {@link #CALLS}.
 */
public class ExecutableValidationTestProcessor extends AbstractProcessor {

    static final List<String> CALLS = new ArrayList<>();

    private ExecutableValidation validation;

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return Set.of("*");
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        if (validation == null) {
            validation = new ExecutableValidation(processingEnv);
        }
        for (Element root : roundEnv.getRootElements()) {
            if (!(root instanceof TypeElement type) || !isSvc(type)) {
                continue;
            }
            for (ExecutableElement method : ElementFilter.methodsIn(processingEnv.getElementUtils().getAllMembers(type))) {
                if (((TypeElement) method.getEnclosingElement()).getQualifiedName().contentEquals("java.lang.Object")) {
                    continue;
                }
                if (!validation.isValidated(type, method)) {
                    continue;
                }
                validation.validatorFor(type, method).ifPresent(calls -> {
                    List<String> arguments = new ArrayList<>();
                    for (int i = 0; i < method.getParameters().size(); i++) {
                        arguments.add("p" + i);
                    }
                    CALLS.add(String.valueOf(calls.parametersCall("this", arguments)));
                    CALLS.add(String.valueOf(calls.returnValueCall("this", "result")));
                });
            }
        }
        validation.writeValidators();
        return false;
    }

    private static boolean isSvc(TypeElement type) {
        for (AnnotationMirror annotation : type.getAnnotationMirrors()) {
            if (annotation.getAnnotationType().toString().equals("t.Svc")) {
                return true;
            }
        }
        return false;
    }
}
