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
