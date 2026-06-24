package org.treblereel.gwt.jakarta.validation.constraints;

import java.util.regex.Pattern;

public class EmailValidator {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof CharSequence) {
            return EMAIL_PATTERN.matcher((CharSequence) value).matches();
        }
        return true;
    }
}
