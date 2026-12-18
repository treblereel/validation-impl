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

import static org.junit.jupiter.api.Assertions.*;

class MessagesTest {

    @Test
    void attributesAndValueAreFilledIn() {
        assertEquals("between 3 and 8, got abc",
                Messages.interpolate("between {min} and {max}, got {validatedValue}", "abc", "min", "3", "max", "8"));
        assertEquals("null", Messages.interpolate("{validatedValue}", null));
    }

    @Test
    void builtInKeysUseTheAttributes() {
        assertEquals("must not be null", Messages.interpolate("{jakarta.validation.constraints.NotNull.message}", null));
        assertEquals("size must be between 1 and 5",
                Messages.interpolate("{jakarta.validation.constraints.Size.message}", null, "min", "1", "max", "5"));
    }

    @Test
    void exclusiveDecimalBoundsDropOrEqualTo() {
        assertEquals("must be greater than 5", Messages.interpolate(
                "{jakarta.validation.constraints.DecimalMin.message}", null, "value", "5", "inclusive", "false"));
        assertEquals("must be less than or equal to 9", Messages.interpolate(
                "{jakarta.validation.constraints.DecimalMax.message}", null, "value", "9", "inclusive", "true"));
    }

    @Test
    void addedKeysAreUsedAndOverrideBuiltIns() {
        Messages.add("test.code", "code {validatedValue} longer than {max}",
                "jakarta.validation.constraints.Null.message", "must be empty");
        assertEquals("code AB longer than 1", Messages.interpolate("{test.code}", "AB", "max", "1"));
        assertEquals("must be empty", Messages.interpolate("{jakarta.validation.constraints.Null.message}", null));
    }

    @Test
    void unknownNamesAndStrayBracesAreKept() {
        assertEquals("{unknown} {} { a {b", Messages.interpolate("{unknown} {} { a {b", null));
        assertEquals("{x 1}", Messages.interpolate("{x {max}}", null, "max", "1"));
    }

    @Test
    void insertedTextIsNotScannedAgain() {
        assertEquals("must match \"\\d{max}\"",
                Messages.interpolate("{jakarta.validation.constraints.Pattern.message}", "{max}",
                        "regexp", "\\d{max}", "max", "3"));
        assertEquals("{max}", Messages.interpolate("{validatedValue}", "{max}", "max", "3"));
    }
}
