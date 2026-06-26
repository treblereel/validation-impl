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
import jakarta.validation.ValidationException;
import org.junit.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.*;

import java.util.Set;

import static org.junit.Assert.*;

@J2clTestInput(ValidatorFactoryTest.class)
public class ValidatorFactoryTest {

    @Test
    public void testValidateSimpleBeanViaFactory() {
        SimpleBean bean = new SimpleBean();
        bean.setName("test");
        Set<ConstraintViolation<SimpleBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    public void testValidateInvalidSimpleBeanViaFactory() {
        SimpleBean bean = new SimpleBean();
        Set<ConstraintViolation<SimpleBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertEquals(1, violations.size());
    }

    @Test
    public void testValidateFullBeanViaFactory() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(200);
        Set<ConstraintViolation<FullBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    public void testValidateInvalidFullBeanViaFactory() {
        FullBean bean = new FullBean();
        bean.setAuthor("Author");
        bean.setPageCount(200);
        Set<ConstraintViolation<FullBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertFalse(violations.isEmpty());
    }

    @Test
    public void testEmptyBeanViaFactoryProducesNoViolations() {
        EmptyBean bean = new EmptyBean();
        Set<ConstraintViolation<EmptyBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test(expected = ValidationException.class)
    public void testUnknownBeanTypeThrows() {
        TestValidatorFactoryImpl.INSTANCE.validate("not a bean");
    }
}
