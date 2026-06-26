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
import org.junit.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.FullBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.FullBeanValidator;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

@J2clTestInput(FullBeanValidatorTest.class)
public class FullBeanValidatorTest {

    @Test
    public void testValidBeanProducesNoViolations() {
        FullBean bean = new FullBean();
        bean.setTitle("My Book");
        bean.setAuthor("Author");
        bean.setPageCount(200);
        bean.setContactEmail("a@b.com");
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    public void testNullTitleProducesViolation() {
        FullBean bean = new FullBean();
        bean.setAuthor("Author");
        bean.setPageCount(200);
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertTrue(paths.contains("title"));
    }

    @Test
    public void testAuthorTooLongProducesViolation() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("A".repeat(101));
        bean.setPageCount(200);
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertTrue(paths.contains("author"));
    }

    @Test
    public void testNegativePageCountProducesViolation() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(-1);
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertTrue(paths.contains("pageCount"));
    }

    @Test
    public void testInvalidEmailProducesViolation() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(200);
        bean.setContactEmail("not-an-email");
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertTrue(paths.contains("contactEmail"));
    }

    @Test
    public void testMultipleConstraintsEvaluateIndependently() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(6000);
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        long pageCountViolations = violations.stream()
                .filter(v -> "pageCount".equals(v.getPropertyPath().toString()))
                .count();
        assertEquals(1, pageCountViolations);
    }
}
