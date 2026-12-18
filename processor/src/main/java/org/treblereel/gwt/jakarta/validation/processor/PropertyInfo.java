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

public class PropertyInfo {

    private final String name;
    private final String getterName;
    private final String returnType;
    private final List<ConstraintInfo> constraints;
    private final boolean cascaded;
    private final String cascadedValidatorFqn;
    private final String methodName;
    private final String cascadeKind;

    public PropertyInfo(String name, String getterName,
                        String returnType, List<ConstraintInfo> constraints) {
        this(name, getterName, returnType, constraints, false, null);
    }

    public PropertyInfo(String name, String getterName,
                        String returnType, List<ConstraintInfo> constraints,
                        boolean cascaded, String cascadedValidatorFqn) {
        this(name, getterName, returnType, constraints, cascaded, cascadedValidatorFqn,
                "validate_" + name);
    }

    public PropertyInfo(String name, String getterName,
                        String returnType, List<ConstraintInfo> constraints,
                        boolean cascaded, String cascadedValidatorFqn, String methodName) {
        this(name, getterName, returnType, constraints, cascaded, cascadedValidatorFqn, methodName,
                cascaded ? "BEAN" : null);
    }

    /**
     * @param returnType   for a cascaded property, the bean type validated (the element type
     *                     for containers)
     * @param cascadeKind  how a cascaded property is traversed: BEAN, LIST, ITERABLE, MAP,
     *                     ARRAY or OPTIONAL; null when not cascaded
     */
    public PropertyInfo(String name, String getterName,
                        String returnType, List<ConstraintInfo> constraints,
                        boolean cascaded, String cascadedValidatorFqn, String methodName,
                        String cascadeKind) {
        this.methodName = methodName;
        this.cascadeKind = cascadeKind;
        this.name = name;
        this.getterName = getterName;
        this.returnType = returnType;
        this.constraints = constraints;
        this.cascaded = cascaded;
        this.cascadedValidatorFqn = cascadedValidatorFqn;
    }

    public String getName() { return name; }
    public String getGetterName() { return getterName; }
    public String getReturnType() { return returnType; }
    public List<ConstraintInfo> getConstraints() { return constraints; }
    public boolean isCascaded() { return cascaded; }
    public String getCascadedValidatorFqn() { return cascadedValidatorFqn; }
    /** Name of the generated per-property method; unique even when a subclass hides a field. */
    public String getMethodName() { return methodName; }
    public String getCascadeKind() { return cascadeKind; }
}