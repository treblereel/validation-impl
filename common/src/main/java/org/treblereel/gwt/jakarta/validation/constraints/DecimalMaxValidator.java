package org.treblereel.gwt.jakarta.validation.constraints;

public class DecimalMaxValidator {
    private double max;
    private boolean inclusive;

    public void initialize(String value, boolean inclusive) {
        this.max = Double.parseDouble(value);
        this.inclusive = inclusive;
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) {
            double d = ((Number) value).doubleValue();
            return inclusive ? d <= max : d < max;
        }
        if (value instanceof CharSequence) {
            try {
                double d = Double.parseDouble(value.toString());
                return inclusive ? d <= max : d < max;
            } catch (NumberFormatException e) {
                return false; // Invalid numeric string
            }
        }
        return true;
    }
}
