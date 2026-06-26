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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DigitsValidatorTest {
    private DigitsValidator validator;

    @BeforeEach void setUp() { validator = new DigitsValidator(); validator.initialize(3, 2); }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void withinLimitsReturnsTrue() { assertTrue(validator.isValid(123.45)); }
    @Test void tooManyIntegerDigitsReturnsFalse() { assertFalse(validator.isValid(1234.5)); }
    @Test void tooManyFractionDigitsReturnsFalse() { assertFalse(validator.isValid(12.345)); }
    @Test void integerOnlyReturnsTrue() { assertTrue(validator.isValid(123)); }
    @Test void zeroReturnsTrue() { assertTrue(validator.isValid(0)); }
    @Test void stringInputReturnsTrue() { assertTrue(validator.isValid("12.34")); }
    @Test void nonNumberReturnsTrue() { assertTrue(validator.isValid(new Object())); }

    @Test void scientificNotationLargeNumber() {
        // 1.0E6 = 1000000, which has 7 integer digits, exceeds limit of 3
        assertFalse(validator.isValid(1.0e6));
    }

    @Test void scientificNotationWithinLimits() {
        validator.initialize(10, 2);
        // 1.0E2 = 100.0, which has 3 integer digits, within limit of 10
        assertTrue(validator.isValid(1.0e2));
    }

    @Test void extremeScientificNotation() {
        // Very large number that stays in scientific notation
        assertFalse(validator.isValid(1.0e100));
    }
}