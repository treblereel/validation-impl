package org.treblereel.gwt.jakarta.validation;

import jakarta.validation.ConstraintViolation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConstraintViolationImplTest {

    @Test
    void ofCreatesViolationWithCorrectFields() {
        ConstraintViolation<String> violation = ConstraintViolationImpl.of(
                "{jakarta.validation.constraints.NotNull.message}",
                "name", null, "rootBean");
        assertEquals("{jakarta.validation.constraints.NotNull.message}", violation.getMessageTemplate());
        assertEquals("{jakarta.validation.constraints.NotNull.message}", violation.getMessage());
        assertEquals("name", violation.getPropertyPath().toString());
        assertNull(violation.getInvalidValue());
        assertEquals("rootBean", violation.getRootBean());
        assertEquals(String.class, violation.getRootBeanClass());
    }

    @Test
    void leafBeanReturnsSameAsRootBean() {
        ConstraintViolation<String> violation = ConstraintViolationImpl.of(
                "msg", "prop", "invalid", "root");
        assertEquals("root", violation.getLeafBean());
    }

    @Test
    void rootBeanClassReturnsNullWhenRootBeanIsNull() {
        ConstraintViolation<String> violation = ConstraintViolationImpl.of(
                "msg", "prop", "val", null);
        assertNull(violation.getRootBeanClass());
    }
}
