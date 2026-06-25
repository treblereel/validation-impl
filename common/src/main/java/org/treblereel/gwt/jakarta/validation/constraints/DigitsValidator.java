package org.treblereel.gwt.jakarta.validation.constraints;

public class DigitsValidator {
    private int maxInteger;
    private int maxFraction;

    public void initialize(int integer, int fraction) {
        this.maxInteger = integer;
        this.maxFraction = fraction;
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        String s;
        if (value instanceof Number) {
            s = value.toString();
            // Handle scientific notation (e.g., "1.0E6")
            if (s.indexOf('E') >= 0 || s.indexOf('e') >= 0) {
                // For scientific notation, convert via double to get proper string representation
                double d = ((Number) value).doubleValue();
                // Check if it's effectively an integer or has fractional part
                if (d == Math.floor(d)) {
                    // Integer value - format without decimal point
                    s = String.valueOf((long) d);
                } else {
                    // Has fractional part - use the double string, which won't have scientific notation
                    // for reasonable values. For extreme values, treat as invalid (too many digits).
                    s = Double.toString(d);
                    if (s.indexOf('E') >= 0 || s.indexOf('e') >= 0) {
                        return false; // Still in scientific notation, too many digits
                    }
                }
            }
        } else if (value instanceof CharSequence) {
            s = value.toString();
        } else {
            return true;
        }
        if (s.startsWith("-")) s = s.substring(1);
        int dotIndex = s.indexOf('.');
        int integerPart = dotIndex == -1 ? s.length() : dotIndex;
        int fractionPart = dotIndex == -1 ? 0 : s.length() - dotIndex - 1;
        return integerPart <= maxInteger && fractionPart <= maxFraction;
    }
}
