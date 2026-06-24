package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NegativeValidatorTest {
    private final NegativeValidator validator = new NegativeValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void negativeReturnsTrue() { assertTrue(validator.isValid(-1)); }
    @Test void zeroReturnsFalse() { assertFalse(validator.isValid(0)); }
    @Test void positiveReturnsFalse() { assertFalse(validator.isValid(1)); }
}
