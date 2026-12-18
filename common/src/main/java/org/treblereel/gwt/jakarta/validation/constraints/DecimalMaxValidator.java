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

public class DecimalMaxValidator {
    private DecimalNumber bound;
    private boolean inclusive;

    public void initialize(String value, boolean inclusive) {
        this.bound = DecimalNumber.parse(value);
        if (bound == null) {
            throw new IllegalArgumentException("Invalid @DecimalMax value: " + value);
        }
        this.inclusive = inclusive;
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        DecimalNumber number;
        if (value instanceof Number) {
            number = DecimalNumber.of((Number) value);
            if (number == null) {
                return ((Number) value).doubleValue() == Double.NEGATIVE_INFINITY;
            }
        } else if (value instanceof CharSequence) {
            number = DecimalNumber.parse((CharSequence) value);
            if (number == null) return false; // not a number
        } else {
            return true;
        }
        int c = number.compareTo(bound);
        return inclusive ? c <= 0 : c < 0;
    }
}
