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

import java.util.List;

public class ConstraintInfo {

    private final String validatorClassName;
    private final String validatorPackage;
    private final String message;
    private final String messageTemplate;
    private final List<String> initArgs;
    private final List<String> groups;
    private final boolean usesContext;
    private final List<String> contextParameters;

    public ConstraintInfo(String validatorClassName, String validatorPackage,
                          String message, String messageTemplate, List<String> initArgs) {
        this(validatorClassName, validatorPackage, message, messageTemplate, initArgs,
                List.of(AnnotationSupport.DEFAULT_GROUP));
    }

    public ConstraintInfo(String validatorClassName, String validatorPackage,
                          String message, String messageTemplate,
                          List<String> initArgs, List<String> groups) {
        this(validatorClassName, validatorPackage, message, messageTemplate, initArgs, groups,
                false, List.of());
    }

    /**
     * @param contextParameters escaped attribute names and values, alternating, used to
     *                          interpolate templates added through the validator context
     */
    public ConstraintInfo(String validatorClassName, String validatorPackage,
                          String message, String messageTemplate,
                          List<String> initArgs, List<String> groups,
                          boolean usesContext, List<String> contextParameters) {
        this.usesContext = usesContext;
        this.contextParameters = contextParameters;
        this.validatorClassName = validatorClassName;
        this.validatorPackage = validatorPackage;
        this.message = message;
        this.messageTemplate = messageTemplate;
        this.initArgs = initArgs;
        this.groups = groups;
    }

    public String getValidatorClassName() { return validatorClassName; }
    public String getValidatorPackage() { return validatorPackage; }
    public String getValidatorQualifiedName() {
        return validatorPackage.isEmpty() ? validatorClassName : validatorPackage + "." + validatorClassName;
    }
    public String getMessage() { return message; }
    public String getMessageTemplate() { return messageTemplate; }
    public List<String> getInitArgs() { return initArgs; }
    public boolean getHasInitialize() { return !initArgs.isEmpty(); }
    public String getInitArgsString() { return String.join(", ", initArgs); }
    /** Fully qualified group names; never empty ({@code Default} when none were declared). */
    public List<String> getGroups() { return groups; }
    public boolean isUsesContext() { return usesContext; }
    public List<String> getContextParameters() { return contextParameters; }
}