package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AssertFalseValidatorTest {
    private final AssertFalseValidator validator = new AssertFalseValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void falseReturnsTrue() { assertTrue(validator.isValid(Boolean.FALSE)); }
    @Test void trueReturnsFalse() { assertFalse(validator.isValid(Boolean.TRUE)); }
    @Test void nonBooleanReturnsTrue() { assertTrue(validator.isValid("string")); }
}
