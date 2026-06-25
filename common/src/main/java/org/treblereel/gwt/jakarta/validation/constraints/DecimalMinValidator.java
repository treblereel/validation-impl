package org.treblereel.gwt.jakarta.validation.constraints;

public class DecimalMinValidator {
    private double min;
    private boolean inclusive;

    public void initialize(String value, boolean inclusive) {
        this.min = Double.parseDouble(value);
        this.inclusive = inclusive;
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) {
            double d = ((Number) value).doubleValue();
            return inclusive ? d >= min : d > min;
        }
        if (value instanceof CharSequence) {
            try {
                double d = Double.parseDouble(value.toString());
                return inclusive ? d >= min : d > min;
            } catch (NumberFormatException e) {
                return false; // Invalid numeric string
            }
        }
        return true;
    }
}
