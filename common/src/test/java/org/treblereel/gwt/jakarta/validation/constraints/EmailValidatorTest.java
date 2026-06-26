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

class EmailValidatorTest {
    private final EmailValidator validator = new EmailValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void validEmailReturnsTrue() { assertTrue(validator.isValid("user@example.com")); }
    @Test void invalidEmailReturnsFalse() { assertFalse(validator.isValid("not-an-email")); }
    @Test void emptyReturnsFalse() { assertFalse(validator.isValid("")); }
    @Test void emailWithSubdomainReturnsTrue() { assertTrue(validator.isValid("a@b.c.com")); }
    @Test void nonCharSequenceReturnsTrue() { assertTrue(validator.isValid(42)); }
}