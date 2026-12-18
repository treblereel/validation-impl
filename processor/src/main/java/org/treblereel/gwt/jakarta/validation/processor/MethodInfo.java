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

/** A validated method of a bean, the model of its methods in the executable validator. */
public class MethodInfo {

    private final String name;
    private final int index;
    private final List<String> parameterClasses;
    private final List<ValueInfo> parameters;
    private final ValueInfo returnValue;

    /**
     * @param index the position of the method among the validated methods of the bean, which
     *              keeps the generated methods of overloads apart
     * @param parameterClasses the erased parameter types, for the method node of the path
     * @param returnValue null for a void method
     */
    public MethodInfo(String name, int index, List<String> parameterClasses,
                      List<ValueInfo> parameters, ValueInfo returnValue) {
        this.name = name;
        this.index = index;
        this.parameterClasses = parameterClasses;
        this.parameters = parameters;
        this.returnValue = returnValue;
    }

    public String getName() { return name; }
    public List<String> getParameterClasses() { return parameterClasses; }
    public List<ValueInfo> getParameters() { return parameters; }
    public ValueInfo getReturnValue() { return returnValue; }

    /** The method that validates the arguments, null when no parameter is validated. */
    public String getParametersMethod() {
        return parameters.stream().anyMatch(ValueInfo::isValidated)
                ? name + "_" + index + "Parameters" : null;
    }

    /** The method that validates the result, null when it is not validated. */
    public String getReturnValueMethod() {
        return returnValue != null && returnValue.isValidated()
                ? name + "_" + index + "ReturnValue" : null;
    }

    boolean isValidated() {
        return getParametersMethod() != null || getReturnValueMethod() != null;
    }
}
