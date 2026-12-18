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

public class NegativeOrZeroValidator {
    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) {
            DecimalNumber number = DecimalNumber.of((Number) value);
            if (number == null) {
                // NaN is invalid; infinities have a sign
                return ((Number) value).doubleValue() == Double.NEGATIVE_INFINITY;
            }
            return number.signum() <= 0;
        }
        return true;
    }
}
