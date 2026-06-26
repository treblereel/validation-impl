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
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.FullBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.FullBeanValidator;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class FullBeanValidatorTest {

    @Test
    void validBeanProducesNoViolations() {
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
    void nullTitleProducesViolation() {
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
    void authorTooLongProducesViolation() {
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
    void negativePageCountProducesViolation() {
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
    void invalidEmailProducesViolation() {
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
    void multipleConstraintsEvaluateIndependently() {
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