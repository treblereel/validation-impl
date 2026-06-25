package org.treblereel.gwt.jakarta.validation.processor;

import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;

public class AptContext {

    private final ProcessingEnvironment processingEnv;
    private RoundEnvironment roundEnv;

    public AptContext(ProcessingEnvironment processingEnv) {
        this.processingEnv = processingEnv;
    }

    public void setRoundEnvironment(RoundEnvironment roundEnv) {
        this.roundEnv = roundEnv;
    }

    public ProcessingEnvironment getProcessingEnv() { return processingEnv; }

    public RoundEnvironment getRoundEnv() { return roundEnv; }
}
