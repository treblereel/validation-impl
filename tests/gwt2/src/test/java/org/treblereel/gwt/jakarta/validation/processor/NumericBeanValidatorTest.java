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

import com.google.gwt.junit.client.GWTTestCase;
import jakarta.validation.ConstraintViolation;
import org.treblereel.gwt.jakarta.validation.processor.beans.NumericBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.NumericBeanValidator;

import java.util.HashSet;
import java.util.Set;

public class NumericBeanValidatorTest extends GWTTestCase {

    private NumericBean bean;

    @Override
    public String getModuleName() {
        return "org.treblereel.gwt.jakarta.validation.ValidationTest";
    }

    @Override
    protected void gwtSetUp() {
        bean = new NumericBean();
        bean.setPrice(50.0);
        bean.setQuantity(1);
        bean.setBalance(0);
        bean.setTemperature(-5.0);
        bean.setOffset(-1);
        bean.setAmount(123.45);
    }

    public void testValidBeanProducesNoViolations() {
        assertTrue(NumericBeanValidator.INSTANCE.validate(bean).isEmpty());
    }

    public void testPriceBelowDecimalMinProducesViolation() {
        bean.setPrice(5.0);
        assertTrue(violationPaths().contains("price"));
    }

    public void testPriceAboveDecimalMaxProducesViolation() {
        bean.setPrice(1000.0);
        assertTrue(violationPaths().contains("price"));
    }

    public void testNegativeQuantityViolatesPositive() {
        bean.setQuantity(-1);
        assertTrue(violationPaths().contains("quantity"));
    }

    public void testZeroQuantityViolatesPositive() {
        bean.setQuantity(0);
        assertTrue(violationPaths().contains("quantity"));
    }

    public void testNegativeBalanceViolatesPositiveOrZero() {
        bean.setBalance(-1);
        assertTrue(violationPaths().contains("balance"));
    }

    public void testPositiveTemperatureViolatesNegative() {
        bean.setTemperature(1.0);
        assertTrue(violationPaths().contains("temperature"));
    }

    public void testPositiveOffsetViolatesNegativeOrZero() {
        bean.setOffset(1);
        assertTrue(violationPaths().contains("offset"));
    }

    public void testTooManyDigitsProducesViolation() {
        bean.setAmount(123456.789);
        assertTrue(violationPaths().contains("amount"));
    }

    private Set<String> violationPaths() {
        Set<String> paths = new HashSet<>();
        for (ConstraintViolation<NumericBean> v : NumericBeanValidator.INSTANCE.validate(bean)) {
            paths.add(v.getPropertyPath().toString());
        }
        return paths;
    }
}
