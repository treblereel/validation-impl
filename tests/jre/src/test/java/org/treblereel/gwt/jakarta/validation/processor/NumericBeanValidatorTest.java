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

import jakarta.validation.ConstraintViolation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.NumericBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.NumericBeanValidator;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class NumericBeanValidatorTest {

    private NumericBean bean;

    @BeforeEach
    void setUp() {
        bean = new NumericBean();
        bean.setPrice(50.0);
        bean.setQuantity(1);
        bean.setBalance(0);
        bean.setTemperature(-5.0);
        bean.setOffset(-1);
        bean.setAmount(123.45);
    }

    @Test
    void validBeanProducesNoViolations() {
        assertTrue(NumericBeanValidator.INSTANCE.validate(bean).isEmpty());
    }

    @Test
    void priceBelowDecimalMinProducesViolation() {
        bean.setPrice(5.0);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("price"));
    }

    @Test
    void priceAboveDecimalMaxProducesViolation() {
        bean.setPrice(1000.0);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("price"));
    }

    @Test
    void negativeQuantityViolatesPositive() {
        bean.setQuantity(-1);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("quantity"));
    }

    @Test
    void zeroQuantityViolatesPositive() {
        bean.setQuantity(0);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("quantity"));
    }

    @Test
    void negativeBalanceViolatesPositiveOrZero() {
        bean.setBalance(-1);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("balance"));
    }

    @Test
    void positiveTemperatureViolatesNegative() {
        bean.setTemperature(1.0);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("temperature"));
    }

    @Test
    void positiveOffsetViolatesNegativeOrZero() {
        bean.setOffset(1);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("offset"));
    }

    @Test
    void tooManyDigitsProducesViolation() {
        bean.setAmount(123456.789);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("amount"));
    }

    private Set<String> violationPaths() {
        return NumericBeanValidator.INSTANCE.validate(bean).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}