package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NullValidatorTest {
    private final NullValidator validator = new NullValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void nonNullReturnsFalse() { assertFalse(validator.isValid("hello")); }
    @Test void emptyStringReturnsFalse() { assertFalse(validator.isValid("")); }
}
