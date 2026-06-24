package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EmailValidatorTest {
    private final EmailValidator validator = new EmailValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void validEmailReturnsTrue() { assertTrue(validator.isValid("user@example.com")); }
    @Test void invalidEmailReturnsFalse() { assertFalse(validator.isValid("not-an-email")); }
    @Test void emptyReturnsFalse() { assertFalse(validator.isValid("")); }
    @Test void emailWithSubdomainReturnsTrue() { assertTrue(validator.isValid("a@b.c.com")); }
    @Test void nonCharSequenceReturnsTrue() { assertTrue(validator.isValid(42)); }
}
