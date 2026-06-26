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

class MaxValidatorTest {
    private MaxValidator validator;

    @BeforeEach void setUp() { validator = new MaxValidator(); validator.initialize(100L); }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void belowMaxReturnsTrue() { assertTrue(validator.isValid(50)); }
    @Test void atMaxReturnsTrue() { assertTrue(validator.isValid(100)); }
    @Test void aboveMaxReturnsFalse() { assertFalse(validator.isValid(101)); }
    @Test void doubleBelowMaxReturnsTrue() { assertTrue(validator.isValid(99.5)); }
    @Test void doubleAtMaxReturnsTrue() { assertTrue(validator.isValid(100.0)); }
    @Test void doubleAboveMaxReturnsFalse() { assertFalse(validator.isValid(100.9)); }
    @Test void nonNumberReturnsTrue() { assertTrue(validator.isValid("string")); }
}