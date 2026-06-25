package org.treblereel.gwt.jakarta.validation.processor;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.*;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ValidatorFactoryTest {

    @Test
    void validateSimpleBeanViaFactory() {
        SimpleBean bean = new SimpleBean();
        bean.setName("test");
        Set<ConstraintViolation<SimpleBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    void validateInvalidSimpleBeanViaFactory() {
        SimpleBean bean = new SimpleBean();
        Set<ConstraintViolation<SimpleBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertEquals(1, violations.size());
    }

    @Test
    void validateFullBeanViaFactory() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(200);
        Set<ConstraintViolation<FullBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    void unknownBeanTypeThrows() {
        assertThrows(ValidationException.class, () ->
                TestValidatorFactoryImpl.INSTANCE.validate("not a bean"));
    }
}
