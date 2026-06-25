package org.treblereel.gwt.jakarta.validation.constraints;

public class MinValidator {
    private long min;

    public void initialize(long min) { this.min = min; }

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) {
            double val = ((Number) value).doubleValue();
            return val >= min;
        }
        return true;
    }
}
