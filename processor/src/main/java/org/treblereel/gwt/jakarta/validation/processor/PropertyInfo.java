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

    public PropertyInfo(String name, String getterName,
                        String returnType, List<ConstraintInfo> constraints) {
        this(name, getterName, returnType, constraints, false, null);
    }

    public PropertyInfo(String name, String getterName,
                        String returnType, List<ConstraintInfo> constraints,
                        boolean cascaded, String cascadedValidatorFqn) {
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
}