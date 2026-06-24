package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DecimalMinValidatorTest {
    @Test void inclusiveBelowReturnsFalse() {
        DecimalMinValidator v = new DecimalMinValidator();
        v.initialize("10.5", true);
        assertFalse(v.isValid(10.4));
    }
    @Test void inclusiveAtReturnsTrue() {
        DecimalMinValidator v = new DecimalMinValidator();
        v.initialize("10.5", true);
        assertTrue(v.isValid(10.5));
    }
    @Test void exclusiveAtReturnsFalse() {
        DecimalMinValidator v = new DecimalMinValidator();
        v.initialize("10.5", false);
        assertFalse(v.isValid(10.5));
    }
    @Test void exclusiveAboveReturnsTrue() {
        DecimalMinValidator v = new DecimalMinValidator();
        v.initialize("10.5", false);
        assertTrue(v.isValid(10.6));
    }
    @Test void nullReturnsTrue() {
        DecimalMinValidator v = new DecimalMinValidator();
        v.initialize("0", true);
        assertTrue(v.isValid(null));
    }
}
