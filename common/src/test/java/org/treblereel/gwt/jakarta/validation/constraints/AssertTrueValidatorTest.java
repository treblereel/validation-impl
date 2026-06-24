package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AssertTrueValidatorTest {
    private final AssertTrueValidator validator = new AssertTrueValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void trueReturnsTrue() { assertTrue(validator.isValid(Boolean.TRUE)); }
    @Test void falseReturnsFalse() { assertFalse(validator.isValid(Boolean.FALSE)); }
    @Test void nonBooleanReturnsTrue() { assertTrue(validator.isValid("string")); }
}
