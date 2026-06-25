package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SizeValidatorTest {
    private SizeValidator validator;

    @BeforeEach void setUp() { validator = new SizeValidator(); validator.initialize(2, 5); }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void stringTooShortReturnsFalse() { assertFalse(validator.isValid("a")); }
    @Test void stringAtMinReturnsTrue() { assertTrue(validator.isValid("ab")); }
    @Test void stringAtMaxReturnsTrue() { assertTrue(validator.isValid("abcde")); }
    @Test void stringTooLongReturnsFalse() { assertFalse(validator.isValid("abcdef")); }
    @Test void collectionTooSmallReturnsFalse() { assertFalse(validator.isValid(List.of("a"))); }
    @Test void collectionAtMinReturnsTrue() { assertTrue(validator.isValid(List.of("a", "b"))); }
    @Test void mapTooSmallReturnsFalse() { assertFalse(validator.isValid(Map.of("k", "v"))); }
    @Test void arrayTooSmallReturnsFalse() { assertFalse(validator.isValid(new Object[]{"a"})); }
    @Test void arrayAtMinReturnsTrue() { assertTrue(validator.isValid(new Object[]{"a", "b"})); }
}
