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
}
