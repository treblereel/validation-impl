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
 * The calls an integration puts around a call of a validated method: each is one statement that
 * throws a {@code ConstraintViolationException} when the arguments or the result are invalid.
 */
public final class MethodValidatorCalls {

    private final String validator;
    private final String parametersMethod;
    private final String returnValueMethod;

    MethodValidatorCalls(String validator, String parametersMethod, String returnValueMethod) {
        this.validator = validator;
        this.parametersMethod = parametersMethod;
        this.returnValueMethod = returnValueMethod;
    }

    /**
     * The validation of the arguments, or null when no parameter is validated.
     *
     * @param target the expression of the bean whose method is called
     * @param arguments the expressions of the arguments, in order
     */
    public String parametersCall(String target, List<String> arguments) {
        if (parametersMethod == null) {
            return null;
        }
        StringBuilder call = new StringBuilder(validator).append('.').append(parametersMethod)
                .append('(').append(target);
        for (String argument : arguments) {
            call.append(", ").append(argument);
        }
        return call.append(");").toString();
    }

    /**
     * The validation of the result, or null when it is not validated.
     *
     * @param target the expression of the bean whose method was called
     * @param result the expression of the result; null for a void method
     */
    public String returnValueCall(String target, String result) {
        if (returnValueMethod == null || result == null) {
            return null;
        }
        return validator + "." + returnValueMethod + "(" + target + ", " + result + ");";
    }
}
