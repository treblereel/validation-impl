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
import org.junit.Test;
import jakarta.validation.ConstraintViolation;
import org.treblereel.gwt.jakarta.validation.processor.beans.messages.MessageBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.messages.MessageBeanValidator;

import java.util.Set;

import static org.junit.Assert.*;

@J2clTestInput(MessageTemplateTest.class)
public class MessageTemplateTest {

    private static ConstraintViolation<MessageBean> only(MessageBean bean) {
        Set<ConstraintViolation<MessageBean>> violations = MessageBeanValidator.INSTANCE.validate(bean);
        assertEquals(1, violations.size());
        return violations.iterator().next();
    }

    @Test
    public void testFileOverridesDefaultMessage() {
        MessageBean bean = new MessageBean();
        bean.setName(" ");
        ConstraintViolation<MessageBean> violation = only(bean);
        assertEquals("is required", violation.getMessage());
        assertEquals("{jakarta.validation.constraints.NotBlank.message}", violation.getMessageTemplate());
    }

    @Test
    public void testCustomKeyWithValidatedValue() {
        MessageBean bean = new MessageBean();
        bean.setCode("ABC");
        ConstraintViolation<MessageBean> violation = only(bean);
        assertEquals("code ABC is not valid", violation.getMessage());
        assertEquals("{bean.code.invalid}", violation.getMessageTemplate());
    }

    @Test
    public void testContextTemplateUsesKeysAttributesAndValue() {
        MessageBean bean = new MessageBean();
        bean.setTag("a b");
        ConstraintViolation<MessageBean> violation = only(bean);
        assertEquals("tag a b must not contain spaces, max 3", violation.getMessage());
        assertEquals("{bean.tag.invalid}", violation.getMessageTemplate());
    }
}
