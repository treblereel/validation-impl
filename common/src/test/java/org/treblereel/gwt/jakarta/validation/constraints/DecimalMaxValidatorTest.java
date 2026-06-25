package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DecimalMaxValidatorTest {
    @Test void inclusiveAboveReturnsFalse() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", true);
        assertFalse(v.isValid(100.6));
    }
    @Test void inclusiveAtReturnsTrue() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", true);
        assertTrue(v.isValid(100.5));
    }
    @Test void exclusiveAtReturnsFalse() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", false);
        assertFalse(v.isValid(100.5));
    }
    @Test void nullReturnsTrue() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("0", true);
        assertTrue(v.isValid(null));
    }

    @Test void validCharSequenceReturnsTrue() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", true);
        assertTrue(v.isValid("99.0"));
        assertTrue(v.isValid("100.5"));
    }

    @Test void invalidCharSequenceReturnsFalse() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", true);
        assertFalse(v.isValid("abc"));
        assertFalse(v.isValid("not-a-number"));
        assertFalse(v.isValid("12.34.56"));
    }
}
