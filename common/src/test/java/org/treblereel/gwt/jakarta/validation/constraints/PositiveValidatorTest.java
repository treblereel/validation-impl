package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PositiveValidatorTest {
    private final PositiveValidator validator = new PositiveValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void positiveReturnsTrue() { assertTrue(validator.isValid(1)); }
    @Test void zeroReturnsFalse() { assertFalse(validator.isValid(0)); }
    @Test void negativeReturnsFalse() { assertFalse(validator.isValid(-1)); }
    @Test void positiveDoubleReturnsTrue() { assertTrue(validator.isValid(0.1)); }
}
