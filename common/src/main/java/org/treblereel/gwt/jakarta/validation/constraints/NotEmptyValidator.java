package org.treblereel.gwt.jakarta.validation.constraints;

import java.util.Collection;
import java.util.Map;

public class NotEmptyValidator {
    public boolean isValid(Object value) {
        if (value == null) return false;
        if (value instanceof CharSequence) return ((CharSequence) value).length() > 0;
        if (value instanceof Collection) return !((Collection<?>) value).isEmpty();
        if (value instanceof Map) return !((Map<?, ?>) value).isEmpty();
        if (value instanceof Object[]) return ((Object[]) value).length > 0;
        return true;
    }
}
