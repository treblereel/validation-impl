package org.treblereel.gwt.jakarta.validation.constraints;

public class MaxValidator {
    private long max;

    public void initialize(long max) { this.max = max; }

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) return ((Number) value).longValue() <= max;
        return true;
    }
}
