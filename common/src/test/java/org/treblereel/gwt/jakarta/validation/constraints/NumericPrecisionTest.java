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

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.*;

/** Exact numeric semantics: no double rounding, NaN invalid, digit counts like BigDecimal. */
class NumericPrecisionTest {

    private static DigitsValidator digits(int integer, int fraction) {
        DigitsValidator validator = new DigitsValidator();
        validator.initialize(integer, fraction);
        return validator;
    }

    @Test
    void digitsIgnoreTrailingZerosOfDoubles() {
        assertTrue(digits(3, 0).isValid(5.0));
        assertFalse(digits(3, 0).isValid(5.5));
        assertTrue(digits(1, 0).isValid(new BigDecimal("5.000")));
    }

    @Test
    void digitsCountLikeBigDecimal() {
        assertFalse(digits(1, 0).isValid(100));
        assertTrue(digits(3, 0).isValid(100));
        assertTrue(digits(1, 0).isValid("007"));
        assertTrue(digits(0, 5).isValid(1.0e-5));
        assertFalse(digits(0, 4).isValid(1.0e-5));
        assertTrue(digits(0, 1).isValid(0.5));
        assertTrue(digits(3, 0).isValid(-123));
    }

    @Test
    void digitsRejectNonNumbers() {
        assertFalse(digits(3, 0).isValid("abc"));
        assertFalse(digits(3, 0).isValid("1.2.3"));
        assertFalse(digits(3, 0).isValid(Double.NaN));
        assertFalse(digits(400, 0).isValid("1e999999"));
    }

    @Test
    void maxIsExactForLongsBeyondDoublePrecision() {
        MaxValidator max = new MaxValidator();
        max.initialize(9007199254740992L);
        assertTrue(max.isValid(9007199254740992L));
        assertFalse(max.isValid(9007199254740993L));
        assertFalse(max.isValid(new BigInteger("9007199254740993")));
        assertTrue(max.isValid(Long.MIN_VALUE));
        assertTrue(max.isValid(Double.NEGATIVE_INFINITY));
        assertFalse(max.isValid(Double.NaN));
    }

    @Test
    void minRejectsNaNAndAcceptsPositiveInfinity() {
        MinValidator min = new MinValidator();
        min.initialize(0);
        assertFalse(min.isValid(Double.NaN));
        assertTrue(min.isValid(Double.POSITIVE_INFINITY));
        assertFalse(min.isValid(-0.5f));
    }

    @Test
    void decimalBoundsAreExact() {
        DecimalMinValidator min = new DecimalMinValidator();
        min.initialize("0.1", true);
        assertTrue(min.isValid(0.1f));
        assertFalse(min.isValid(new BigDecimal("0.0999999999999999999999")));
        assertFalse(min.isValid("abc"));
        assertTrue(min.isValid("1e2"));

        DecimalMaxValidator max = new DecimalMaxValidator();
        max.initialize("10", false);
        assertFalse(max.isValid(10));
        assertTrue(max.isValid(new BigDecimal("9.99999999999999999999")));
        assertThrows(IllegalArgumentException.class, () -> new DecimalMaxValidator().initialize("x", true));
    }

    @Test
    void signValidatorsHandleTinyValuesNegativeZeroAndNaN() {
        assertTrue(new PositiveValidator().isValid(new BigDecimal("1E-400")));
        assertFalse(new PositiveValidator().isValid(-0.0));
        assertTrue(new PositiveOrZeroValidator().isValid(-0.0));
        assertFalse(new PositiveValidator().isValid(Double.NaN));
        assertFalse(new NegativeOrZeroValidator().isValid(Float.NaN));
        assertTrue(new NegativeValidator().isValid(Double.NEGATIVE_INFINITY));
    }

    @Test
    void notEmptyHandlesPrimitiveArrays() {
        assertFalse(new NotEmptyValidator().isValid(new int[0]));
        assertTrue(new NotEmptyValidator().isValid(new int[] {1}));
        assertFalse(new NotEmptyValidator().isValid(new double[0]));
    }
}
