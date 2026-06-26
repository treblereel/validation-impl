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
import org.treblereel.gwt.jakarta.validation.processor.beans.StringBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.StringBeanValidator;

import java.util.HashSet;
import java.util.Set;

public class StringBeanValidatorTest extends GWTTestCase {

    private StringBean bean;

    @Override
    public String getModuleName() {
        return "org.treblereel.gwt.jakarta.validation.ValidationTest";
    }

    @Override
    protected void gwtSetUp() {
        bean = new StringBean();
        bean.setName("Alice");
        bean.setCode("ABC");
        bean.setLabel("Hello");
        bean.setActive(true);
        bean.setDeleted(false);
    }

    public void testValidBeanProducesNoViolations() {
        assertTrue(StringBeanValidator.INSTANCE.validate(bean).isEmpty());
    }

    public void testBlankNameViolatesNotBlank() {
        bean.setName("   ");
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("name"));
    }

    public void testEmptyCodeViolatesNotEmpty() {
        bean.setCode("");
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("code"));
    }

    public void testNonMatchingLabelViolatesPattern() {
        bean.setLabel("lowercase");
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("label"));
    }

    public void testFalseActiveViolatesAssertTrue() {
        bean.setActive(false);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("active"));
    }

    public void testTrueDeletedViolatesAssertFalse() {
        bean.setDeleted(true);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("deleted"));
    }

    private Set<String> violationPaths() {
        Set<String> paths = new HashSet<>();
        for (ConstraintViolation<StringBean> v : StringBeanValidator.INSTANCE.validate(bean)) {
            paths.add(v.getPropertyPath().toString());
        }
        return paths;
    }
}
