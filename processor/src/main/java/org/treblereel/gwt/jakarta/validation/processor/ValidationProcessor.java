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
// Beans are found by their fields' annotations, custom constraints included, so every class
// of the compilation has to be seen.
@SupportedAnnotationTypes("*")
public class ValidationProcessor extends AbstractProcessor {

    private AptContext context;
    private BeanValidatorGenerator beanValidatorGenerator;
    private AnnotationSupport annotations;
    private boolean messagesRead;

    /** Generated code uses only Java 8 constructs, so any source level the compiler accepts is fine. */
    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        this.context = new AptContext(processingEnv);
        this.beanValidatorGenerator = new BeanValidatorGenerator(context);
        this.annotations = new AnnotationSupport(processingEnv);
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        if (roundEnv.processingOver()) return false;

        context.setRoundEnvironment(roundEnv);
        if (!messagesRead) {
            messagesRead = true;
            context.setUserMessages(MessagesFile.read(processingEnv));
            if (!context.getUserMessages().isEmpty()) {
                MessagesFile.generate(processingEnv, context.getUserMessages());
            }
        }
        collectInterfaces(roundEnv.getRootElements());

        Set<TypeElement> beans = new LinkedHashSet<>();
        collectBeans(roundEnv.getRootElements(), beans);

        Set<TypeElement> allBeans = new LinkedHashSet<>(beans);
        Set<String> processed = new HashSet<>();
        Queue<TypeElement> queue = new LinkedList<>(beans);

        while (!queue.isEmpty()) {
            TypeElement current = queue.poll();
            String fqn = current.getQualifiedName().toString();
            if (processed.contains(fqn)) continue;
            processed.add(fqn);

            for (TypeElement cascaded : beanValidatorGenerator.collectCascadedTypes(current)) {
                if (!processed.contains(cascaded.getQualifiedName().toString())) {
                    allBeans.add(cascaded);
                    queue.add(cascaded);
                }
            }
        }

        for (TypeElement bean : allBeans) {
            beanValidatorGenerator.generate(bean);
        }

        return false;
    }

    /**
     * Adds every class of this round, nested ones included, that is a bean (see
     * {@link AnnotationSupport#isBean}). Classes a generated validator cannot refer to (private,
     * local, anonymous) are reported with a warning instead of failing the build.
     */
    private void collectBeans(Collection<? extends Element> elements, Set<TypeElement> beans) {
        for (Element element : elements) {
            if (!(element instanceof TypeElement type)) {
                continue;
            }
            if (type.getKind() != ElementKind.ANNOTATION_TYPE) {
                // On an annotation type a constraint composes another one; that is reported where it is used.
                for (AnnotationMirror annotation : type.getAnnotationMirrors()) {
                    if (annotations.isConstraint(annotation) || annotations.isConstraintContainer(annotation)) {
                        processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
                                "Class-level constraints are not supported yet (@"
                                        + AnnotationSupport.simpleNameOf(annotation) + " on " + type.getSimpleName() + ")",
                                type, annotation);
                    }
                }
            }
            if (AnnotationSupport.isBeanKind(type) && annotations.isBean(type)) {
                String unreachable = AnnotationSupport.unreachableReason(type);
                if (unreachable == null) {
                    beans.add(type);
                } else {
                    processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING,
                            "Constraints of '" + type.getSimpleName() + "' are not validated: validation is"
                                    + " not supported for " + unreachable, type);
                }
            }
            collectBeans(type.getEnclosedElements(), beans);
        }
    }

    /**
     * Records the interfaces of this round, nested ones included: they are the candidate
     * validation groups whose hierarchy the generated validators expand at compile time.
     */
    private void collectInterfaces(Collection<? extends Element> elements) {
        for (Element element : elements) {
            if (!(element instanceof TypeElement type)) {
                continue;
            }
            if (type.getKind() == ElementKind.INTERFACE && context.getKnownInterfaces().add(type)) {
                for (AnnotationMirror annotation : type.getAnnotationMirrors()) {
                    if (annotation.getAnnotationType().toString().equals(AnnotationSupport.GROUP_SEQUENCE)) {
                        processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
                                "Group sequences (@GroupSequence) are not supported yet", type, annotation);
                    }
                }
            }
            collectInterfaces(type.getEnclosedElements());
        }
    }
}