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

package org.treblereel.gwt.jakarta.validation;

import jakarta.validation.ConstraintViolation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConstraintViolationImplTest {

    @Test
    void ofCreatesViolationWithCorrectFields() {
        ConstraintViolation<String> violation = ConstraintViolationImpl.of(
                "must not be null",
                "{jakarta.validation.constraints.NotNull.message}",
                "name", null, "rootBean");
        assertEquals("must not be null", violation.getMessage());
        assertEquals("{jakarta.validation.constraints.NotNull.message}", violation.getMessageTemplate());
        assertEquals("name", violation.getPropertyPath().toString());
        assertNull(violation.getInvalidValue());
        assertEquals("rootBean", violation.getRootBean());
        assertEquals(String.class, violation.getRootBeanClass());
    }

    @Test
    void leafBeanReturnsSameAsRootBean() {
        ConstraintViolation<String> violation = ConstraintViolationImpl.of(
                "msg", "template", "prop", "invalid", "root");
        assertEquals("root", violation.getLeafBean());
    }

    @Test
    void rootBeanClassReturnsNullWhenRootBeanIsNull() {
        ConstraintViolation<String> violation = ConstraintViolationImpl.of(
                "msg", "template", "prop", "val", null);
        assertNull(violation.getRootBeanClass());
    }
}