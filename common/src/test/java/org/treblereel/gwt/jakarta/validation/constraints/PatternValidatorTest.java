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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PatternValidatorTest {
    private PatternValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PatternValidator();
        validator.initialize("\\d+");
    }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void matchingReturnsTrue() { assertTrue(validator.isValid("12345")); }
    @Test void nonMatchingReturnsFalse() { assertFalse(validator.isValid("abc")); }
    @Test void emptyReturnsFalse() { assertFalse(validator.isValid("")); }
    @Test void nonCharSequenceReturnsTrue() { assertTrue(validator.isValid(42)); }

    @Test void partialMatchReturnsFalse() {
        assertFalse(validator.isValid("123abc"));
    }

    @Test void stringBuilderIsCharSequence() {
        assertTrue(validator.isValid(new StringBuilder("999")));
    }

    @Test void stringBufferIsCharSequence() {
        assertTrue(validator.isValid(new StringBuffer("42")));
    }

    @Test void singleDigitMatches() {
        assertTrue(validator.isValid("7"));
    }

    @Test void whitespaceOnlyReturnsFalse() {
        assertFalse(validator.isValid("  "));
    }

    @Test void mixedWhitespaceAndDigitsReturnsFalse() {
        assertFalse(validator.isValid(" 123 "));
    }

    @Test void emailPattern() {
        PatternValidator emailValidator = new PatternValidator();
        emailValidator.initialize("^[\\w.]+@[\\w.]+\\.[a-zA-Z]{2,}$");
        assertTrue(emailValidator.isValid("user@example.com"));
        assertFalse(emailValidator.isValid("not-an-email"));
        assertFalse(emailValidator.isValid("@missing.com"));
        assertFalse(emailValidator.isValid("user@"));
    }

    @Test void anchoredPattern() {
        PatternValidator v = new PatternValidator();
        v.initialize("^[A-Z][a-z]+$");
        assertTrue(v.isValid("Hello"));
        assertFalse(v.isValid("hello"));
        assertFalse(v.isValid("HELLO"));
        assertFalse(v.isValid("hELLO"));
    }

    @Test void optionalGroupPattern() {
        PatternValidator v = new PatternValidator();
        v.initialize("^colou?r$");
        assertTrue(v.isValid("color"));
        assertTrue(v.isValid("colour"));
        assertFalse(v.isValid("colouur"));
    }

    @Test void dotStarMatchesAnything() {
        PatternValidator v = new PatternValidator();
        v.initialize(".*");
        assertTrue(v.isValid("anything"));
        assertTrue(v.isValid(""));
        assertTrue(v.isValid("12345"));
    }

    @Test void exactLiteralPattern() {
        PatternValidator v = new PatternValidator();
        v.initialize("hello");
        assertTrue(v.isValid("hello"));
        assertFalse(v.isValid("Hello"));
        assertFalse(v.isValid("hello world"));
    }

    @Test void unicodeLetters() {
        PatternValidator v = new PatternValidator();
        v.initialize("\\d+");
        assertFalse(v.isValid("привет"));
    }

    @Test void reInitializeWithDifferentPattern() {
        assertTrue(validator.isValid("123"));
        assertFalse(validator.isValid("abc"));

        validator.initialize("[a-z]+");
        assertTrue(validator.isValid("abc"));
        assertFalse(validator.isValid("123"));
    }

    @Test void phoneNumberPattern() {
        PatternValidator v = new PatternValidator();
        v.initialize("^\\+?\\d{1,3}[-.\\s]?\\d{3,14}$");
        assertTrue(v.isValid("+1-5551234567"));
        assertTrue(v.isValid("5551234567"));
        assertFalse(v.isValid("abc-def-ghij"));
    }

    @Test void characterClassWithNegation() {
        PatternValidator v = new PatternValidator();
        v.initialize("^[^0-9]+$");
        assertTrue(v.isValid("abcdef"));
        assertFalse(v.isValid("abc123"));
        assertFalse(v.isValid("123"));
    }

    @Test void quantifierBounds() {
        PatternValidator v = new PatternValidator();
        v.initialize("^\\d{3,5}$");
        assertFalse(v.isValid("12"));
        assertTrue(v.isValid("123"));
        assertTrue(v.isValid("12345"));
        assertFalse(v.isValid("123456"));
    }
}