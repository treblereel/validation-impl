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
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SizeValidatorTest {
    private SizeValidator validator;

    @BeforeEach void setUp() { validator = new SizeValidator(); validator.initialize(2, 5); }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void stringTooShortReturnsFalse() { assertFalse(validator.isValid("a")); }
    @Test void stringAtMinReturnsTrue() { assertTrue(validator.isValid("ab")); }
    @Test void stringAtMaxReturnsTrue() { assertTrue(validator.isValid("abcde")); }
    @Test void stringTooLongReturnsFalse() { assertFalse(validator.isValid("abcdef")); }
    @Test void collectionTooSmallReturnsFalse() { assertFalse(validator.isValid(List.of("a"))); }
    @Test void collectionAtMinReturnsTrue() { assertTrue(validator.isValid(List.of("a", "b"))); }
    @Test void mapTooSmallReturnsFalse() { assertFalse(validator.isValid(Map.of("k", "v"))); }
    @Test void arrayTooSmallReturnsFalse() { assertFalse(validator.isValid(new Object[]{"a"})); }
    @Test void arrayAtMinReturnsTrue() { assertTrue(validator.isValid(new Object[]{"a", "b"})); }

    @Test void intArrayTooSmall() { assertFalse(validator.isValid(new int[]{1})); }
    @Test void intArrayValid() { assertTrue(validator.isValid(new int[]{1, 2, 3})); }
    @Test void longArrayValid() { assertTrue(validator.isValid(new long[]{1L, 2L})); }
    @Test void byteArrayTooLarge() { assertFalse(validator.isValid(new byte[]{1, 2, 3, 4, 5, 6})); }
    @Test void shortArrayValid() { assertTrue(validator.isValid(new short[]{1, 2})); }
    @Test void charArrayValid() { assertTrue(validator.isValid(new char[]{'a', 'b', 'c'})); }
    @Test void booleanArrayValid() { assertTrue(validator.isValid(new boolean[]{true, false})); }
    @Test void floatArrayValid() { assertTrue(validator.isValid(new float[]{1.0f, 2.0f})); }
    @Test void doubleArrayTooSmall() { assertFalse(validator.isValid(new double[]{1.0})); }
}