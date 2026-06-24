package org.treblereel.gwt.jakarta.validation.constraints;

public class NullValidator {
    public boolean isValid(Object value) {
        return value == null;
    }
}
