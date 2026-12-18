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

public class NotEmptyValidator {
    public boolean isValid(Object value) {
        if (value == null) return false;
        if (value instanceof CharSequence) return ((CharSequence) value).length() > 0;
        if (value instanceof Collection) return !((Collection<?>) value).isEmpty();
        if (value instanceof Map) return !((Map<?, ?>) value).isEmpty();
        if (value instanceof Object[]) return ((Object[]) value).length > 0;
        if (value instanceof int[]) return ((int[]) value).length > 0;
        if (value instanceof long[]) return ((long[]) value).length > 0;
        if (value instanceof byte[]) return ((byte[]) value).length > 0;
        if (value instanceof short[]) return ((short[]) value).length > 0;
        if (value instanceof char[]) return ((char[]) value).length > 0;
        if (value instanceof boolean[]) return ((boolean[]) value).length > 0;
        if (value instanceof float[]) return ((float[]) value).length > 0;
        if (value instanceof double[]) return ((double[]) value).length > 0;
        return true;
    }
}