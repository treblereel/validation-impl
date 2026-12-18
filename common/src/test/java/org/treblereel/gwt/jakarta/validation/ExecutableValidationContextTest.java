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
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExecutableValidationContextTest {

    static class Svc {
    }

    private final Svc svc = new Svc();

    @Test
    void throwIfInvalidCarriesViolationsAndParameters() {
        Object[] params = {null};
        ValidationContext<Svc> ctx = ValidationContext.forParameters(svc, params);
        ctx.addViolation("must not be null", "{jakarta.validation.constraints.NotNull.message}",
                PropertyPathImpl.root().method("save", String.class).parameter("order", 0), null, svc);

        ConstraintViolationException e = assertThrows(ConstraintViolationException.class, ctx::throwIfInvalid);

        assertEquals(1, e.getConstraintViolations().size());
        ConstraintViolation<?> violation = e.getConstraintViolations().iterator().next();
        assertSame(params, violation.getExecutableParameters());
        assertNull(violation.getExecutableReturnValue());
        assertSame(svc, violation.getRootBean());
        assertEquals("save.order", violation.getPropertyPath().toString());
    }

    @Test
    void returnValueViolationCarriesTheReturnValue() {
        ValidationContext<Svc> ctx = ValidationContext.forReturnValue(svc, "x");
        ctx.addViolation("bad", "bad", PropertyPathImpl.root().method("find").returnValue(), "x", svc);

        ConstraintViolationException e = assertThrows(ConstraintViolationException.class, ctx::throwIfInvalid);

        ConstraintViolation<?> violation = e.getConstraintViolations().iterator().next();
        assertEquals("x", violation.getExecutableReturnValue());
        assertNull(violation.getExecutableParameters());
    }

    @Test
    void throwIfInvalidIsSilentWithoutViolations() {
        assertDoesNotThrow(ValidationContext.forReturnValue(svc, "x")::throwIfInvalid);
    }

    @Test
    void executableContextsActivateTheDefaultGroupOnly() {
        ValidationContext<Svc> ctx = ValidationContext.forParameters(svc, new Object[0]);
        assertTrue(ctx.isActive(jakarta.validation.groups.Default.class));
        assertFalse(ctx.isActive(Svc.class));
    }
}
