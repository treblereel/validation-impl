package org.treblereel.gwt.jakarta.validation.constraints;

public class AssertFalseValidator {
    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Boolean) return !(Boolean) value;
        return true;
    }
}
