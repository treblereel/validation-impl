package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PatternValidatorTest {
    private PatternValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PatternValidator();
        validator.initialize("\\d+");
    }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void matchingReturnsTrue() { assertTrue(validator.isValid("12345")); }
    @Test void nonMatchingReturnsFalse() { assertFalse(validator.isValid("abc")); }
    @Test void emptyReturnsFalse() { assertFalse(validator.isValid("")); }
    @Test void nonCharSequenceReturnsTrue() { assertTrue(validator.isValid(42)); }
}
