package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NotNullValidatorTest {
    private final NotNullValidator validator = new NotNullValidator();

    @Test void nullReturnsFalse() { assertFalse(validator.isValid(null)); }
    @Test void nonNullReturnsTrue() { assertTrue(validator.isValid("hello")); }
    @Test void emptyStringReturnsTrue() { assertTrue(validator.isValid("")); }
    @Test void zeroReturnsTrue() { assertTrue(validator.isValid(0)); }
}
