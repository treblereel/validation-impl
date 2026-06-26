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

import com.google.gwt.junit.client.GWTTestCase;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ValidationException;
import org.treblereel.gwt.jakarta.validation.processor.beans.*;

import java.util.Set;

public class ValidatorFactoryTest extends GWTTestCase {

    @Override
    public String getModuleName() {
        return "org.treblereel.gwt.jakarta.validation.ValidationTest";
    }

    public void testValidateSimpleBeanViaFactory() {
        SimpleBean bean = new SimpleBean();
        bean.setName("test");
        Set<ConstraintViolation<SimpleBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    public void testValidateInvalidSimpleBeanViaFactory() {
        SimpleBean bean = new SimpleBean();
        Set<ConstraintViolation<SimpleBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertEquals(1, violations.size());
    }

    public void testValidateFullBeanViaFactory() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(200);
        Set<ConstraintViolation<FullBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    public void testValidateInvalidFullBeanViaFactory() {
        FullBean bean = new FullBean();
        bean.setAuthor("Author");
        bean.setPageCount(200);
        Set<ConstraintViolation<FullBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertFalse(violations.isEmpty());
    }

    public void testEmptyBeanViaFactoryProducesNoViolations() {
        EmptyBean bean = new EmptyBean();
        Set<ConstraintViolation<EmptyBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    public void testUnknownBeanTypeThrows() {
        try {
            TestValidatorFactoryImpl.INSTANCE.validate("not a bean");
            fail("Expected ValidationException");
        } catch (ValidationException e) {
            // expected
        }
    }
}
