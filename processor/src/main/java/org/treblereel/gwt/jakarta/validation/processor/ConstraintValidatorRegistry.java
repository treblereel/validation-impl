package org.treblereel.gwt.jakarta.validation.processor;

import java.util.*;

public class ConstraintValidatorRegistry {

    public static class ConstraintMapping {
        public final String validatorSimpleName;
        public final String validatorPackage;
        public final List<String> initParameterNames;

        ConstraintMapping(String validatorSimpleName, String validatorPackage,
                          String... initParams) {
            this.validatorSimpleName = validatorSimpleName;
            this.validatorPackage = validatorPackage;
            this.initParameterNames = initParams.length > 0
                    ? Collections.unmodifiableList(Arrays.asList(initParams))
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
