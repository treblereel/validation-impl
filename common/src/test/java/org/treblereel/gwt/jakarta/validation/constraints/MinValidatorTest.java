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

class MinValidatorTest {
    private MinValidator validator;
    private MinValidator zeroValidator;

    @BeforeEach void setUp() {
        validator = new MinValidator();
        validator.initialize(10L);
        zeroValidator = new MinValidator();
        zeroValidator.initialize(0L);
    }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void belowMinReturnsFalse() { assertFalse(validator.isValid(9)); }
    @Test void atMinReturnsTrue() { assertTrue(validator.isValid(10)); }
    @Test void aboveMinReturnsTrue() { assertTrue(validator.isValid(100)); }
    @Test void longBelowMinReturnsFalse() { assertFalse(validator.isValid(9L)); }
    @Test void longAtMinReturnsTrue() { assertTrue(validator.isValid(10L)); }
    @Test void doubleBelowMinReturnsFalse() { assertFalse(validator.isValid(9.5)); }
    @Test void doubleAtMinReturnsTrue() { assertTrue(validator.isValid(10.0)); }
    @Test void doubleAboveMinReturnsTrue() { assertTrue(validator.isValid(10.5)); }
    @Test void zeroMinNegativeDoubleReturnsFalse() { assertFalse(zeroValidator.isValid(-0.5)); }
    @Test void zeroMinPositiveDoubleReturnsTrue() { assertTrue(zeroValidator.isValid(0.5)); }
    @Test void nonNumberReturnsTrue() { assertTrue(validator.isValid("string")); }
}