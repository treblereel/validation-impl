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
    @Test void nonNumberReturnsTrue() { assertTrue(validator.isValid("string")); }
}
