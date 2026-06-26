/*
 * Copyright © 2026 Treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.treblereel.gwt.jakarta.validation.processor;

import com.google.j2cl.junit.apt.J2clTestInput;
import jakarta.validation.ConstraintViolation;
import org.junit.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.custom.CustomConstraintBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.custom.CustomConstraintBeanValidator;

import java.util.Set;

import static org.junit.Assert.*;

@J2clTestInput(CustomConstraintBeanValidatorTest.class)
public class CustomConstraintBeanValidatorTest {

    private final CustomConstraintBeanValidator validator = CustomConstraintBeanValidator.INSTANCE;

    @Test
    public void testValidPhonePassesDefaultPattern() {
        CustomConstraintBean bean = new CustomConstraintBean();
        bean.setPhone("+1234567890");
        bean.setUsPhone("555-123-4567");
        Set<ConstraintViolation<CustomConstraintBean>> violations = validator.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    public void testNullPhoneIsValid() {
        CustomConstraintBean bean = new CustomConstraintBean();
        bean.setPhone(null);
        bean.setUsPhone(null);
        Set<ConstraintViolation<CustomConstraintBean>> violations = validator.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    public void testInvalidPhoneFailsDefaultPattern() {
        CustomConstraintBean bean = new CustomConstraintBean();
        bean.setPhone("not-a-phone");
        bean.setUsPhone("555-123-4567");
        Set<ConstraintViolation<CustomConstraintBean>> violations = validator.validate(bean);
        assertEquals(1, violations.size());
        ConstraintViolation<CustomConstraintBean> v = violations.iterator().next();
        assertEquals("phone", v.getPropertyPath().toString());
        assertEquals("invalid phone number", v.getMessage());
    }

    @Test
    public void testInvalidUsPhoneFailsCustomPattern() {
        CustomConstraintBean bean = new CustomConstraintBean();
        bean.setPhone("+1234567890");
        bean.setUsPhone("12345");
        Set<ConstraintViolation<CustomConstraintBean>> violations = validator.validate(bean);
        assertEquals(1, violations.size());
        ConstraintViolation<CustomConstraintBean> v = violations.iterator().next();
        assertEquals("usPhone", v.getPropertyPath().toString());
        assertEquals("must be in format XXX-XXX-XXXX", v.getMessage());
    }

    @Test
    public void testBothInvalidProducesTwoViolations() {
        CustomConstraintBean bean = new CustomConstraintBean();
        bean.setPhone("abc");
        bean.setUsPhone("abc");
        Set<ConstraintViolation<CustomConstraintBean>> violations = validator.validate(bean);
        assertEquals(2, violations.size());
    }

    @Test
    public void testCustomMessageOverridesDefault() {
        CustomConstraintBean bean = new CustomConstraintBean();
        bean.setPhone("+1234567890");
        bean.setUsPhone("bad");
        Set<ConstraintViolation<CustomConstraintBean>> violations = validator.validate(bean);
        ConstraintViolation<CustomConstraintBean> v = violations.iterator().next();
        assertEquals("must be in format XXX-XXX-XXXX", v.getMessage());
        assertEquals("must be in format XXX-XXX-XXXX", v.getMessageTemplate());
    }
}
