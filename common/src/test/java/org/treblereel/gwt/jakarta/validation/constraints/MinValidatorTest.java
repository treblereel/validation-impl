package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MinValidatorTest {
    private MinValidator validator;

    @BeforeEach void setUp() { validator = new MinValidator(); validator.initialize(10L); }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void belowMinReturnsFalse() { assertFalse(validator.isValid(9)); }
    @Test void atMinReturnsTrue() { assertTrue(validator.isValid(10)); }
    @Test void aboveMinReturnsTrue() { assertTrue(validator.isValid(100)); }
    @Test void longBelowMinReturnsFalse() { assertFalse(validator.isValid(9L)); }
    @Test void longAtMinReturnsTrue() { assertTrue(validator.isValid(10L)); }
    @Test void nonNumberReturnsTrue() { assertTrue(validator.isValid("string")); }
}
