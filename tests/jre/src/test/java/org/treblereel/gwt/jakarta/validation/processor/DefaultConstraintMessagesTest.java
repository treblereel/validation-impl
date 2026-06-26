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

import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DefaultConstraintMessagesTest {

    @Test
    void notNullResolvesWithoutParams() {
        String msg = DefaultConstraintMessages.resolve(
                "jakarta.validation.constraints.NotNull", Collections.emptyMap());
        assertEquals("must not be null", msg);
    }

    @Test
    void sizeResolvesWithParams() {
        String msg = DefaultConstraintMessages.resolve(
                "jakarta.validation.constraints.Size", Map.of("min", "1", "max", "100"));
        assertEquals("size must be between 1 and 100", msg);
    }

    @Test
    void minResolvesWithValue() {
        String msg = DefaultConstraintMessages.resolve(
                "jakarta.validation.constraints.Min", Map.of("value", "5"));
        assertEquals("must be greater than or equal to 5", msg);
    }

    @Test
    void patternResolvesWithRegexp() {
        String msg = DefaultConstraintMessages.resolve(
                "jakarta.validation.constraints.Pattern", Map.of("regexp", "^[A-Z].*$"));
        assertEquals("must match \"^[A-Z].*$\"", msg);
    }

    @Test
    void digitsResolvesWithIntegerAndFraction() {
        String msg = DefaultConstraintMessages.resolve(
                "jakarta.validation.constraints.Digits", Map.of("integer", "5", "fraction", "2"));
        assertEquals("numeric value out of bounds (<5 digits>.<2 digits> expected)", msg);
    }

    @Test
    void unknownAnnotationReturnsFqn() {
        String msg = DefaultConstraintMessages.resolve(
                "com.example.Custom", Collections.emptyMap());
        assertEquals("com.example.Custom", msg);
    }

    @Test
    void all18ConstraintsHaveMessages() {
        String[] constraints = {
                "NotNull", "Null", "AssertTrue", "AssertFalse", "NotBlank", "NotEmpty",
                "Email", "Pattern", "Size", "Min", "Max", "DecimalMin", "DecimalMax",
                "Positive", "PositiveOrZero", "Negative", "NegativeOrZero", "Digits"
        };
        for (String name : constraints) {
            String fqn = "jakarta.validation.constraints." + name;
            String msg = DefaultConstraintMessages.resolve(fqn, Collections.emptyMap());
            assertNotNull(msg, "Missing message for " + name);
            assertNotEquals(fqn, msg, "Message not resolved for " + name);
        }
    }
}