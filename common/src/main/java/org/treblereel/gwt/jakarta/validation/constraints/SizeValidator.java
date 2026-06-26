/*
 * Copyright © 2026 Treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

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
        else if (value instanceof int[]) size = ((int[]) value).length;
        else if (value instanceof long[]) size = ((long[]) value).length;
        else if (value instanceof byte[]) size = ((byte[]) value).length;
        else if (value instanceof short[]) size = ((short[]) value).length;
        else if (value instanceof char[]) size = ((char[]) value).length;
        else if (value instanceof boolean[]) size = ((boolean[]) value).length;
        else if (value instanceof float[]) size = ((float[]) value).length;
        else if (value instanceof double[]) size = ((double[]) value).length;
        else return true;
        return size >= min && size <= max;
    }
}