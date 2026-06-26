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

import com.google.j2cl.junit.apt.J2clTestInput;
import jakarta.validation.ConstraintViolation;
import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.NumericBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.NumericBeanValidator;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

@J2clTestInput(NumericBeanValidatorTest.class)
public class NumericBeanValidatorTest {

    private NumericBean bean;

    @Before
    public void setUp() {
        bean = new NumericBean();
        bean.setPrice(50.0);
        bean.setQuantity(1);
        bean.setBalance(0);
        bean.setTemperature(-5.0);
        bean.setOffset(-1);
        bean.setAmount(123.45);
    }

    @Test
    public void testValidBeanProducesNoViolations() {
        assertTrue(NumericBeanValidator.INSTANCE.validate(bean).isEmpty());
    }

    @Test
    public void testPriceBelowDecimalMinProducesViolation() {
        bean.setPrice(5.0);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("price"));
    }

    @Test
    public void testPriceAboveDecimalMaxProducesViolation() {
        bean.setPrice(1000.0);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("price"));
    }

    @Test
    public void testNegativeQuantityViolatesPositive() {
        bean.setQuantity(-1);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("quantity"));
    }

    @Test
    public void testZeroQuantityViolatesPositive() {
        bean.setQuantity(0);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("quantity"));
    }

    @Test
    public void testNegativeBalanceViolatesPositiveOrZero() {
        bean.setBalance(-1);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("balance"));
    }

    @Test
    public void testPositiveTemperatureViolatesNegative() {
        bean.setTemperature(1.0);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("temperature"));
    }

    @Test
    public void testPositiveOffsetViolatesNegativeOrZero() {
        bean.setOffset(1);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("offset"));
    }

    @Test
    public void testTooManyDigitsProducesViolation() {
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
