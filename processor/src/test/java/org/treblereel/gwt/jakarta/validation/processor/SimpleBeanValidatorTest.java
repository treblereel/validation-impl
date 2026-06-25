package org.treblereel.gwt.jakarta.validation.processor;

import jakarta.validation.ConstraintViolation;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.SimpleBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.SimpleBeanValidator;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SimpleBeanValidatorTest {

    @Test
    void validBeanProducesNoViolations() {
        SimpleBean bean = new SimpleBean();
        bean.setName("test");
        Set<ConstraintViolation<SimpleBean>> violations =
                SimpleBeanValidator.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    void nullNameProducesViolation() {
        SimpleBean bean = new SimpleBean();
        Set<ConstraintViolation<SimpleBean>> violations =
                SimpleBeanValidator.INSTANCE.validate(bean);
        assertEquals(1, violations.size());
        ConstraintViolation<SimpleBean> violation = violations.iterator().next();
        assertEquals("name", violation.getPropertyPath().toString());
        assertEquals("{jakarta.validation.constraints.NotNull.message}",
                violation.getMessageTemplate());
        assertNull(violation.getInvalidValue());
        assertSame(bean, violation.getRootBean());
    }
}
