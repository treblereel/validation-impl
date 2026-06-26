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
import org.treblereel.gwt.jakarta.validation.processor.beans.StringBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.StringBeanValidator;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

@J2clTestInput(StringBeanValidatorTest.class)
public class StringBeanValidatorTest {

    private StringBean bean;

    @Before
    public void setUp() {
        bean = new StringBean();
        bean.setName("Alice");
        bean.setCode("ABC");
        bean.setLabel("Hello");
        bean.setActive(true);
        bean.setDeleted(false);
    }

    @Test
    public void testValidBeanProducesNoViolations() {
        assertTrue(StringBeanValidator.INSTANCE.validate(bean).isEmpty());
    }

    @Test
    public void testBlankNameViolatesNotBlank() {
        bean.setName("   ");
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("name"));
    }

    @Test
    public void testEmptyCodeViolatesNotEmpty() {
        bean.setCode("");
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("code"));
    }

    @Test
    public void testNonMatchingLabelViolatesPattern() {
        bean.setLabel("lowercase");
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("label"));
    }

    @Test
    public void testFalseActiveViolatesAssertTrue() {
        bean.setActive(false);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("active"));
    }

    @Test
    public void testTrueDeletedViolatesAssertFalse() {
        bean.setDeleted(true);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("deleted"));
    }

    private Set<String> violationPaths() {
        return StringBeanValidator.INSTANCE.validate(bean).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
