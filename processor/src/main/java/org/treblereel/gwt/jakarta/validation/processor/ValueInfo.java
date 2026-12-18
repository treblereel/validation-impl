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

/**
 * A parameter or a return value of a validated method: its constraints and how {@code @Valid}
 * cascades into it.
 */
public class ValueInfo {

    private final String name;
    private final int index;
    private final String type;
    private final List<ConstraintInfo> constraints;
    private final String cascadeKind;
    private final String cascadedValidatorFqn;
    private final String elementType;

    /**
     * @param name the parameter name, or the method name for a return value
     * @param type the erased type of the value, as written in generated code
     * @param cascadeKind null when the value is not cascaded into
     */
    public ValueInfo(String name, int index, String type, List<ConstraintInfo> constraints,
                     String cascadeKind, String cascadedValidatorFqn, String elementType) {
        this.name = name;
        this.index = index;
        this.type = type;
        this.constraints = constraints;
        this.cascadeKind = cascadeKind;
        this.cascadedValidatorFqn = cascadedValidatorFqn;
        this.elementType = elementType;
    }

    public String getName() { return name; }
    public int getIndex() { return index; }
    public String getType() { return type; }
    public List<ConstraintInfo> getConstraints() { return constraints; }
    public boolean isCascaded() { return cascadeKind != null; }
    public String getCascadeKind() { return cascadeKind; }
    public String getCascadedValidatorFqn() { return cascadedValidatorFqn; }
    public String getElementType() { return elementType; }

    /** Whether there is anything to check: a constraint or a cascade. */
    public boolean isValidated() {
        return !constraints.isEmpty() || cascadeKind != null;
    }
}
