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

/**
 * Exact decimal value parsed from a number's string form, for comparisons and digit counts
 * without {@code double} rounding and without {@code BigDecimal} or {@code java.util.regex}
 * (neither is reliably available in J2CL).
 *
 * <p>Normalized like {@code BigDecimal.stripTrailingZeros()}: no leading zeros in the integer
 * part, no trailing zeros in the fraction, zero is never negative.
 */
final class DecimalNumber {

    /** Exponents beyond this are rejected instead of expanded into huge digit strings. */
    private static final int MAX_EXPONENT = 1000;

    final boolean negative;
    /** Integer digits without leading zeros; empty for values below one. */
    final String integer;
    /** Fraction digits without trailing zeros. */
    final String fraction;

    private DecimalNumber(boolean negative, String integer, String fraction) {
        this.negative = negative && !(integer.isEmpty() && fraction.isEmpty());
        this.integer = integer;
        this.fraction = fraction;
    }

    /** Exact value of a number, or null for NaN, infinities and unparseable forms. */
    static DecimalNumber of(Number value) {
        if (value instanceof Byte || value instanceof Short || value instanceof Integer
                || value instanceof Long) {
            return parse(Long.toString(value.longValue()));
        }
        return parse(value.toString());
    }

    /**
     * Parses {@code [+-]digits[.digits][(e|E)[+-]digits]}; returns null for anything else,
     * including NaN, Infinity and exponents beyond {@value #MAX_EXPONENT}.
     */
    static DecimalNumber parse(CharSequence text) {
        String s = text.toString().trim();
        int i = 0;
        boolean negative = false;
        if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) {
            negative = s.charAt(i) == '-';
            i++;
        }
        int integerStart = i;
        while (i < s.length() && isDigit(s.charAt(i))) i++;
        String integer = s.substring(integerStart, i);
        String fraction = "";
        if (i < s.length() && s.charAt(i) == '.') {
            int fractionStart = ++i;
            while (i < s.length() && isDigit(s.charAt(i))) i++;
            fraction = s.substring(fractionStart, i);
        }
        if (integer.isEmpty() && fraction.isEmpty()) {
            return null;
        }
        int exponent = 0;
        if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
            i++;
            boolean negativeExponent = false;
            if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) {
                negativeExponent = s.charAt(i) == '-';
                i++;
            }
            int exponentStart = i;
            while (i < s.length() && isDigit(s.charAt(i))) i++;
            String digits = s.substring(exponentStart, i);
            if (digits.isEmpty() || digits.length() > 4) {
                return null;
            }
            exponent = Integer.parseInt(digits);
            if (exponent > MAX_EXPONENT) {
                return null;
            }
            if (negativeExponent) {
                exponent = -exponent;
            }
        }
        if (i != s.length()) {
            return null;
        }

        // Shift the decimal point by the exponent.
        String digits = integer + fraction;
        int point = integer.length() + exponent;
        if (point <= 0) {
            integer = "";
            fraction = zeros(-point) + digits;
        } else if (point >= digits.length()) {
            integer = digits + zeros(point - digits.length());
            fraction = "";
        } else {
            integer = digits.substring(0, point);
            fraction = digits.substring(point);
        }
        return new DecimalNumber(negative, stripLeadingZeros(integer), stripTrailingZeros(fraction));
    }

    /** Signum-style comparison of the exact values. */
    int compareTo(DecimalNumber other) {
        if (negative != other.negative) {
            return negative ? -1 : 1;
        }
        int magnitude = compareMagnitude(other);
        return negative ? -magnitude : magnitude;
    }

    int signum() {
        if (integer.isEmpty() && fraction.isEmpty()) {
            return 0;
        }
        return negative ? -1 : 1;
    }

    private int compareMagnitude(DecimalNumber other) {
        if (integer.length() != other.integer.length()) {
            return integer.length() < other.integer.length() ? -1 : 1;
        }
        int c = integer.compareTo(other.integer);
        if (c != 0) {
            return c < 0 ? -1 : 1;
        }
        int length = Math.max(fraction.length(), other.fraction.length());
        c = padRight(fraction, length).compareTo(padRight(other.fraction, length));
        return c < 0 ? -1 : (c > 0 ? 1 : 0);
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static String zeros(int count) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < count; i++) {
            result.append('0');
        }
        return result.toString();
    }

    private static String padRight(String s, int length) {
        return s.length() >= length ? s : s + zeros(length - s.length());
    }

    private static String stripLeadingZeros(String s) {
        int i = 0;
        while (i < s.length() && s.charAt(i) == '0') i++;
        return s.substring(i);
    }

    private static String stripTrailingZeros(String s) {
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == '0') end--;
        return s.substring(0, end);
    }
}
