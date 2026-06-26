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

package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DecimalMaxValidatorTest {
    @Test void inclusiveAboveReturnsFalse() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", true);
        assertFalse(v.isValid(100.6));
    }
    @Test void inclusiveAtReturnsTrue() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", true);
        assertTrue(v.isValid(100.5));
    }
    @Test void exclusiveAtReturnsFalse() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", false);
        assertFalse(v.isValid(100.5));
    }
    @Test void nullReturnsTrue() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("0", true);
        assertTrue(v.isValid(null));
    }

    @Test void validCharSequenceReturnsTrue() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", true);
        assertTrue(v.isValid("99.0"));
        assertTrue(v.isValid("100.5"));
    }

    @Test void invalidCharSequenceReturnsFalse() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", true);
        assertFalse(v.isValid("abc"));
        assertFalse(v.isValid("not-a-number"));
        assertFalse(v.isValid("12.34.56"));
    }
}