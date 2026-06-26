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
    private double max;
    private boolean inclusive;

    public void initialize(String value, boolean inclusive) {
        this.max = Double.parseDouble(value);
        this.inclusive = inclusive;
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) {
            double d = ((Number) value).doubleValue();
            return inclusive ? d <= max : d < max;
        }
        if (value instanceof CharSequence) {
            try {
                double d = Double.parseDouble(value.toString());
                return inclusive ? d <= max : d < max;
            } catch (NumberFormatException e) {
                return false; // Invalid numeric string
            }
        }
        return true;
    }
}