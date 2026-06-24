package org.treblereel.gwt.jakarta.validation.constraints;

public class NotBlankValidator {
    public boolean isValid(Object value) {
        if (value == null) return false;
        if (value instanceof CharSequence) {
            return ((CharSequence) value).toString().trim().length() > 0;
        }
        return true;
    }
}
