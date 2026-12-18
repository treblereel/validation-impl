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

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class ConstraintValidatorContextImplTest {

    private static ConstraintValidatorContextImpl context(Object value) {
        Messages.add("test.ctx.k", "limit");
        return new ConstraintValidatorContextImpl("{test.ctx.default}", value, "max", "4");
    }

    @Test
    void templatesResolveKeysAttributesAndValue() {
        ConstraintValidatorContextImpl context = context("x");
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate("{test.ctx.k} {max}").addConstraintViolation();
        context.buildConstraintViolationWithTemplate("{validatedValue}!").addConstraintViolation();
        context.buildConstraintViolationWithTemplate("{unknown}").addConstraintViolation();
        assertEquals(Arrays.asList("limit 4", "x!", "{unknown}"), context.getMessages());
        assertEquals(Arrays.asList("{test.ctx.k} {max}", "{validatedValue}!", "{unknown}"), context.getMessageTemplates());
    }

    @Test
    void defaultViolationIsFilledInToo() {
        Messages.add("test.ctx.default", "default {max}");
        ConstraintValidatorContextImpl context = context(null);
        assertEquals(Arrays.asList("default 4"), context.getMessages());
        assertEquals(Arrays.asList("{test.ctx.default}"), context.getMessageTemplates());
    }
}
