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
import org.treblereel.gwt.jakarta.validation.processor.beans.SimpleBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.SimpleBeanValidator;

import java.util.Set;

public class SimpleBeanValidatorTest extends GWTTestCase {

    @Override
    public String getModuleName() {
        return "org.treblereel.gwt.jakarta.validation.ValidationTest";
    }

    public void testValidBeanProducesNoViolations() {
        SimpleBean bean = new SimpleBean();
        bean.setName("test");
        Set<ConstraintViolation<SimpleBean>> violations =
                SimpleBeanValidator.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    public void testNullNameProducesViolation() {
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
