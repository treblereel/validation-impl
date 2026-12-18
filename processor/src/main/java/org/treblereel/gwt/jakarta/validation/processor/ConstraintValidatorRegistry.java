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

import java.util.*;

public class ConstraintValidatorRegistry {

    public static class ConstraintMapping {
        public final String validatorSimpleName;
        public final String validatorPackage;
        public final List<String> initParameterNames;
        /** True when the validator is called as {@code isValid(value, context)}. */
        public final boolean usesContext;

        ConstraintMapping(String validatorSimpleName, String validatorPackage,
                          String... initParams) {
            this(validatorSimpleName, validatorPackage, false, initParams);
        }

        ConstraintMapping(String validatorSimpleName, String validatorPackage,
                          boolean usesContext, String... initParams) {
            this.validatorSimpleName = validatorSimpleName;
            this.validatorPackage = validatorPackage;
            this.usesContext = usesContext;
            this.initParameterNames = initParams.length > 0
                    ? List.of(initParams)
                    : Collections.emptyList();
        }
    }

    private static final String PKG = "org.treblereel.gwt.jakarta.validation.constraints";
    private static final Map<String, ConstraintMapping> MAPPINGS = new LinkedHashMap<>();

    static {
        register("jakarta.validation.constraints.NotNull", "NotNullValidator");
        register("jakarta.validation.constraints.Null", "NullValidator");
        register("jakarta.validation.constraints.AssertTrue", "AssertTrueValidator");
        register("jakarta.validation.constraints.AssertFalse", "AssertFalseValidator");
        register("jakarta.validation.constraints.NotBlank", "NotBlankValidator");
        register("jakarta.validation.constraints.NotEmpty", "NotEmptyValidator");
        register("jakarta.validation.constraints.Pattern", "PatternValidator", "regexp");
        register("jakarta.validation.constraints.Email", "EmailValidator");
        register("jakarta.validation.constraints.Size", "SizeValidator", "min", "max");
        register("jakarta.validation.constraints.Min", "MinValidator", "value");
        register("jakarta.validation.constraints.Max", "MaxValidator", "value");
        register("jakarta.validation.constraints.DecimalMin", "DecimalMinValidator", "value", "inclusive");
        register("jakarta.validation.constraints.DecimalMax", "DecimalMaxValidator", "value", "inclusive");
        register("jakarta.validation.constraints.Positive", "PositiveValidator");
        register("jakarta.validation.constraints.PositiveOrZero", "PositiveOrZeroValidator");
        register("jakarta.validation.constraints.Negative", "NegativeValidator");
        register("jakarta.validation.constraints.NegativeOrZero", "NegativeOrZeroValidator");
        register("jakarta.validation.constraints.Digits", "DigitsValidator", "integer", "fraction");
    }

    private static void register(String annotationFqn, String validatorSimpleName,
                                  String... initParams) {
        MAPPINGS.put(annotationFqn, new ConstraintMapping(validatorSimpleName, PKG, initParams));
    }

    public static ConstraintMapping getMapping(String annotationQualifiedName) {
        return MAPPINGS.get(annotationQualifiedName);
    }

    public static boolean isConstraint(String annotationQualifiedName) {
        return MAPPINGS.containsKey(annotationQualifiedName);
    }
}