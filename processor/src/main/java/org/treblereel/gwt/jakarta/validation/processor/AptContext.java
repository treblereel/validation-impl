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

import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.TypeElement;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class AptContext {

    private final ProcessingEnvironment processingEnv;
    private RoundEnvironment roundEnv;
    /** Interfaces declared in the sources compiled so far: candidate validation groups. */
    private final Set<TypeElement> knownInterfaces = new LinkedHashSet<>();
    /** Entries of ValidationMessages.properties; empty when there is no such file. */
    private Map<String, String> userMessages = Map.of();

    Map<String, String> getUserMessages() { return userMessages; }

    void setUserMessages(Map<String, String> userMessages) { this.userMessages = userMessages; }

    public AptContext(ProcessingEnvironment processingEnv) {
        this.processingEnv = processingEnv;
    }

    public void setRoundEnvironment(RoundEnvironment roundEnv) {
        this.roundEnv = roundEnv;
    }

    public ProcessingEnvironment getProcessingEnv() { return processingEnv; }

    public RoundEnvironment getRoundEnv() { return roundEnv; }

    public Set<TypeElement> getKnownInterfaces() { return knownInterfaces; }
}