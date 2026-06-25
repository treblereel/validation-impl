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
            TypeElement typeElement = (TypeElement) element;
            validatableBeans.add(typeElement);
            validatableGenerator.generate(typeElement);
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
