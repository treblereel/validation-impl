package org.treblereel.gwt.jakarta.validation.constraints;

public class NotNullValidator {
    public boolean isValid(Object value) {
        return value != null;
    }
}
