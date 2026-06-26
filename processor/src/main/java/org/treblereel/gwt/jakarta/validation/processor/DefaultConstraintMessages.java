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

import java.util.LinkedHashMap;
import java.util.Map;

public class DefaultConstraintMessages {

    private static final Map<String, String> MESSAGES = new LinkedHashMap<>();

    static {
        MESSAGES.put("jakarta.validation.constraints.NotNull", "must not be null");
        MESSAGES.put("jakarta.validation.constraints.Null", "must be null");
        MESSAGES.put("jakarta.validation.constraints.AssertTrue", "must be true");
        MESSAGES.put("jakarta.validation.constraints.AssertFalse", "must be false");
        MESSAGES.put("jakarta.validation.constraints.NotBlank", "must not be blank");
        MESSAGES.put("jakarta.validation.constraints.NotEmpty", "must not be empty");
        MESSAGES.put("jakarta.validation.constraints.Email", "must be a well-formed email address");
        MESSAGES.put("jakarta.validation.constraints.Pattern", "must match \"{regexp}\"");
        MESSAGES.put("jakarta.validation.constraints.Size", "size must be between {min} and {max}");
        MESSAGES.put("jakarta.validation.constraints.Min", "must be greater than or equal to {value}");
        MESSAGES.put("jakarta.validation.constraints.Max", "must be less than or equal to {value}");
        MESSAGES.put("jakarta.validation.constraints.DecimalMin", "must be greater than or equal to {value}");
        MESSAGES.put("jakarta.validation.constraints.DecimalMax", "must be less than or equal to {value}");
        MESSAGES.put("jakarta.validation.constraints.Positive", "must be greater than 0");
        MESSAGES.put("jakarta.validation.constraints.PositiveOrZero", "must be greater than or equal to 0");
        MESSAGES.put("jakarta.validation.constraints.Negative", "must be less than 0");
        MESSAGES.put("jakarta.validation.constraints.NegativeOrZero", "must be less than or equal to 0");
        MESSAGES.put("jakarta.validation.constraints.Digits", "numeric value out of bounds (<{integer} digits>.<{fraction} digits> expected)");
    }

    public static String resolve(String annotationFqn, Map<String, String> params) {
        String template = MESSAGES.get(annotationFqn);
        if (template == null) {
            return annotationFqn;
        }
        String result = template;
        for (Map.Entry<String, String> entry : params.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return result;
    }
}