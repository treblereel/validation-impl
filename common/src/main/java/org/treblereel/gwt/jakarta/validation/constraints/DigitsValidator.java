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

public class DigitsValidator {
    private int maxInteger;
    private int maxFraction;

    public void initialize(int integer, int fraction) {
        this.maxInteger = integer;
        this.maxFraction = fraction;
    }

    /**
     * Counts digits like {@code BigDecimal.stripTrailingZeros()}: {@code 5.0} has one integer
     * and no fraction digit, {@code 0.5} has no integer and one fraction digit. A string that
     * is not a number is invalid; NaN and infinities are invalid.
     */
    public boolean isValid(Object value) {
        if (value == null) return true;
        DecimalNumber number;
        if (value instanceof Number) {
            number = DecimalNumber.of((Number) value);
        } else if (value instanceof CharSequence) {
            number = DecimalNumber.parse((CharSequence) value);
        } else {
            return true;
        }
        if (number == null) return false;
        return number.integer.length() <= maxInteger && number.fraction.length() <= maxFraction;
    }
}
