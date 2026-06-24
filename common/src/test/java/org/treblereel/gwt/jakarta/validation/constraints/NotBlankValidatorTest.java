package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NotBlankValidatorTest {
    private final NotBlankValidator validator = new NotBlankValidator();

    @Test void nullReturnsFalse() { assertFalse(validator.isValid(null)); }
    @Test void emptyReturnsFalse() { assertFalse(validator.isValid("")); }
    @Test void blankReturnsFalse() { assertFalse(validator.isValid("   ")); }
    @Test void nonBlankReturnsTrue() { assertTrue(validator.isValid("hello")); }
    @Test void tabOnlyReturnsFalse() { assertFalse(validator.isValid("\t")); }
    @Test void nonCharSequenceReturnsTrue() { assertTrue(validator.isValid(42)); }
}
