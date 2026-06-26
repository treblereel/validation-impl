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

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConstraintValidatorRegistryTest {

    @Test
    void notNullIsMapped() {
        assertTrue(ConstraintValidatorRegistry.isConstraint("jakarta.validation.constraints.NotNull"));
        ConstraintValidatorRegistry.ConstraintMapping mapping =
                ConstraintValidatorRegistry.getMapping("jakarta.validation.constraints.NotNull");
        assertNotNull(mapping);
        assertEquals("NotNullValidator", mapping.validatorSimpleName);
        assertTrue(mapping.initParameterNames.isEmpty());
    }

    @Test
    void sizeIsMappedWithInitParams() {
        ConstraintValidatorRegistry.ConstraintMapping mapping =
                ConstraintValidatorRegistry.getMapping("jakarta.validation.constraints.Size");
        assertNotNull(mapping);
        assertEquals("SizeValidator", mapping.validatorSimpleName);
        assertEquals(2, mapping.initParameterNames.size());
        assertEquals("min", mapping.initParameterNames.get(0));
        assertEquals("max", mapping.initParameterNames.get(1));
    }

    @Test
    void minIsMappedWithValueParam() {
        ConstraintValidatorRegistry.ConstraintMapping mapping =
                ConstraintValidatorRegistry.getMapping("jakarta.validation.constraints.Min");
        assertNotNull(mapping);
        assertEquals("MinValidator", mapping.validatorSimpleName);
        assertEquals(1, mapping.initParameterNames.size());
        assertEquals("value", mapping.initParameterNames.get(0));
    }

    @Test
    void unknownAnnotationReturnsNull() {
        assertFalse(ConstraintValidatorRegistry.isConstraint("com.example.Custom"));
        assertNull(ConstraintValidatorRegistry.getMapping("com.example.Custom"));
    }

    @Test
    void all18ConstraintsRegistered() {
        String[] constraints = {
                "NotNull", "Null", "AssertTrue", "AssertFalse", "NotBlank", "NotEmpty",
                "Pattern", "Email", "Size", "Min", "Max", "DecimalMin", "DecimalMax",
                "Positive", "PositiveOrZero", "Negative", "NegativeOrZero", "Digits"
        };
        for (String name : constraints) {
            assertTrue(ConstraintValidatorRegistry.isConstraint(
                    "jakarta.validation.constraints." + name), "Missing: " + name);
        }
    }
}