package org.treblereel.gwt.jakarta.validation.constraints;

import java.util.regex.Pattern;

public class PatternValidator {
    private Pattern pattern;

    public void initialize(String regexp) {
        this.pattern = Pattern.compile(regexp);
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof CharSequence) {
            return pattern.matcher((CharSequence) value).matches();
        }
        return true;
    }
}
