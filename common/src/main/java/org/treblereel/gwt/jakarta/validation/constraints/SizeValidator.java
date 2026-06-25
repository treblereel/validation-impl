package org.treblereel.gwt.jakarta.validation.constraints;

import java.util.Collection;
import java.util.Map;

public class SizeValidator {
    private int min;
    private int max;

    public void initialize(int min, int max) {
        this.min = min;
        this.max = max;
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        int size;
        if (value instanceof CharSequence) size = ((CharSequence) value).length();
        else if (value instanceof Collection) size = ((Collection<?>) value).size();
        else if (value instanceof Map) size = ((Map<?, ?>) value).size();
        else if (value instanceof Object[]) size = ((Object[]) value).length;
        else return true;
        return size >= min && size <= max;
    }
}
