package org.treblereel.gwt.jakarta.validation.constraints;

public class PositiveOrZeroValidator {
    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) return ((Number) value).doubleValue() >= 0;
        return true;
    }
}
