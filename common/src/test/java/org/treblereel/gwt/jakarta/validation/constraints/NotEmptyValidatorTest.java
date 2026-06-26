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
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class NotEmptyValidatorTest {
    private final NotEmptyValidator validator = new NotEmptyValidator();

    @Test void nullReturnsFalse() { assertFalse(validator.isValid(null)); }
    @Test void emptyStringReturnsFalse() { assertFalse(validator.isValid("")); }
    @Test void nonEmptyStringReturnsTrue() { assertTrue(validator.isValid("a")); }
    @Test void emptyCollectionReturnsFalse() { assertFalse(validator.isValid(Collections.emptyList())); }
    @Test void nonEmptyCollectionReturnsTrue() { assertTrue(validator.isValid(List.of("a"))); }
    @Test void emptyMapReturnsFalse() { assertFalse(validator.isValid(Collections.emptyMap())); }
    @Test void nonEmptyMapReturnsTrue() { assertTrue(validator.isValid(Map.of("k", "v"))); }
    @Test void emptyArrayReturnsFalse() { assertFalse(validator.isValid(new Object[0])); }
    @Test void nonEmptyArrayReturnsTrue() { assertTrue(validator.isValid(new Object[]{"a"})); }
}