package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class NotEmptyValidatorTest {
    private final NotEmptyValidator validator = new NotEmptyValidator();

    @Test void nullReturnsFalse() { assertFalse(validator.isValid(null)); }
    @Test void emptyStringReturnsFalse() { assertFalse(validator.isValid("")); }
    @Test void nonEmptyStringReturnsTrue() { assertTrue(validator.isValid("a")); }
    @Test void emptyCollectionReturnsFalse() { assertFalse(validator.isValid(Collections.emptyList())); }
    @Test void nonEmptyCollectionReturnsTrue() { assertTrue(validator.isValid(List.of("a"))); }
    @Test void emptyMapReturnsFalse() { assertFalse(validator.isValid(Collections.emptyMap())); }
    @Test void nonEmptyMapReturnsTrue() { assertTrue(validator.isValid(Map.of("k", "v"))); }
    @Test void emptyArrayReturnsFalse() { assertFalse(validator.isValid(new Object[0])); }
    @Test void nonEmptyArrayReturnsTrue() { assertTrue(validator.isValid(new Object[]{"a"})); }
}
