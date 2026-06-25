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
