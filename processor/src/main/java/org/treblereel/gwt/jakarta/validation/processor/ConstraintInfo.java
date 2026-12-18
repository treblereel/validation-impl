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
    private final String messageTemplate;
    private final List<String> initArgs;
    private final List<String> groups;
    private final boolean usesContext;
    private final List<String> attributes;

    /**
     * @param messageTemplate escaped message template, filled in at runtime
     * @param attributes      escaped attribute names and values, alternating, for the template
     */
    public ConstraintInfo(String validatorClassName, String validatorPackage, String messageTemplate,
                          List<String> initArgs, List<String> groups,
                          boolean usesContext, List<String> attributes) {
        this.usesContext = usesContext;
        this.attributes = attributes;
        this.validatorClassName = validatorClassName;
        this.validatorPackage = validatorPackage;
        this.messageTemplate = messageTemplate;
        this.initArgs = initArgs;
        this.groups = groups;
    }

    public String getValidatorClassName() { return validatorClassName; }
    public String getValidatorPackage() { return validatorPackage; }
    public String getValidatorQualifiedName() {
        return validatorPackage.isEmpty() ? validatorClassName : validatorPackage + "." + validatorClassName;
    }
    public String getMessageTemplate() { return messageTemplate; }
    public List<String> getInitArgs() { return initArgs; }
    public boolean getHasInitialize() { return !initArgs.isEmpty(); }
    public String getInitArgsString() { return String.join(", ", initArgs); }
    /** Fully qualified group names; never empty ({@code Default} when none were declared). */
    public List<String> getGroups() { return groups; }
    public boolean isUsesContext() { return usesContext; }
    public List<String> getAttributes() { return attributes; }

}