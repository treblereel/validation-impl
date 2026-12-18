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

import java.util.HashMap;
import java.util.Map;

/**
 * Violation messages. A template such as {@code "size must be between {min} and {max}"} is
 * filled in at runtime: each {@code {name}} becomes the constraint attribute of that name, the
 * validated value ({@code {validatedValue}}), or the text of a message key. A key's text may use
 * attributes and {@code {validatedValue}}, but not other keys. Anything else is left as written.
 *
 * <p>Keys are the built-in English texts ({@code jakarta.validation.constraints.NotNull.message}
 * and friends) and the entries of the application's {@code ValidationMessages.properties}, which
 * the processor turns into an {@link #add} call.
 */
public final class Messages {

    public static final String VALIDATED_VALUE = "validatedValue";

    private static final Map<String, String> DEFAULTS = new HashMap<>();
    private static final Map<String, String> ADDED = new HashMap<>();

    static {
        builtIn("NotNull", "must not be null");
        builtIn("Null", "must be null");
        builtIn("AssertTrue", "must be true");
        builtIn("AssertFalse", "must be false");
        builtIn("NotBlank", "must not be blank");
        builtIn("NotEmpty", "must not be empty");
        builtIn("Email", "must be a well-formed email address");
        builtIn("Pattern", "must match \"{regexp}\"");
        builtIn("Size", "size must be between {min} and {max}");
        builtIn("Min", "must be greater than or equal to {value}");
        builtIn("Max", "must be less than or equal to {value}");
        builtIn("DecimalMin", "must be greater than or equal to {value}");
        builtIn("DecimalMax", "must be less than or equal to {value}");
        builtIn("Positive", "must be greater than 0");
        builtIn("PositiveOrZero", "must be greater than or equal to 0");
        builtIn("Negative", "must be less than 0");
        builtIn("NegativeOrZero", "must be less than or equal to 0");
        builtIn("Digits", "numeric value out of bounds (<{integer} digits>.<{fraction} digits> expected)");
    }

    private Messages() {
    }

    private static void builtIn(String constraint, String text) {
        DEFAULTS.put("jakarta.validation.constraints." + constraint + ".message", text);
    }

    /** Adds message keys, alternating key and text; they override the built-in texts. */
    public static void add(String... keysAndTexts) {
        for (int i = 0; i + 1 < keysAndTexts.length; i += 2) {
            ADDED.put(keysAndTexts[i], keysAndTexts[i + 1]);
        }
    }

    /**
     * @param attributes attribute names and values, alternating: {@code "min", "3", "max", "8"}
     */
    public static String interpolate(String template, Object validatedValue, String... attributes) {
        return interpolate(template, validatedValue, attributes, true);
    }

    private static String interpolate(String template, Object value, String[] attributes, boolean keys) {
        StringBuilder out = new StringBuilder();
        int start = 0;
        int open = template.indexOf('{');
        while (open >= 0) {
            int end = open + 1;
            while (end < template.length() && template.charAt(end) != '{' && template.charAt(end) != '}') {
                end++;
            }
            if (end == template.length()) {
                break;
            }
            if (template.charAt(end) == '}') {
                String text = text(template.substring(open + 1, end), value, attributes, keys);
                if (text != null) {
                    out.append(template.substring(start, open)).append(text);
                    start = end + 1;
                }
                end++;
            }
            open = template.indexOf('{', end);
        }
        return out.append(template.substring(start)).toString();
    }

    private static String text(String name, Object value, String[] attributes, boolean keys) {
        String attribute = attribute(attributes, name);
        if (attribute != null) {
            return attribute;
        }
        if (name.equals(VALIDATED_VALUE)) {
            return String.valueOf(value);
        }
        if (!keys) {
            return null;
        }
        String text = ADDED.get(name);
        if (text == null) {
            text = DEFAULTS.get(name);
            if (text != null && "false".equals(attribute(attributes, "inclusive"))) {
                text = text.replace(" or equal to", ""); // exclusive @DecimalMin / @DecimalMax
            }
        }
        return text == null ? null : interpolate(text, value, attributes, false);
    }

    private static String attribute(String[] attributes, String name) {
        for (int i = 0; i + 1 < attributes.length; i += 2) {
            if (attributes[i].equals(name)) {
                return attributes[i + 1];
            }
        }
        return null;
    }
}
