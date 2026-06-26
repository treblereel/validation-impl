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
import org.treblereel.gwt.jakarta.validation.processor.beans.FullBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.FullBeanValidator;

import java.util.HashSet;
import java.util.Set;

public class FullBeanValidatorTest extends GWTTestCase {

    @Override
    public String getModuleName() {
        return "org.treblereel.gwt.jakarta.validation.ValidationTest";
    }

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

    public void testNullTitleProducesViolation() {
        FullBean bean = new FullBean();
        bean.setAuthor("Author");
        bean.setPageCount(200);
        Set<String> paths = violationPaths(FullBeanValidator.INSTANCE.validate(bean));
        assertTrue(paths.contains("title"));
    }

    public void testAuthorTooLongProducesViolation() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 101; i++) sb.append("A");
        bean.setAuthor(sb.toString());
        bean.setPageCount(200);
        Set<String> paths = violationPaths(FullBeanValidator.INSTANCE.validate(bean));
        assertTrue(paths.contains("author"));
    }

    public void testNegativePageCountProducesViolation() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(-1);
        Set<String> paths = violationPaths(FullBeanValidator.INSTANCE.validate(bean));
        assertTrue(paths.contains("pageCount"));
    }

    public void testInvalidEmailProducesViolation() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(200);
        bean.setContactEmail("not-an-email");
        Set<String> paths = violationPaths(FullBeanValidator.INSTANCE.validate(bean));
        assertTrue(paths.contains("contactEmail"));
    }

    public void testMultipleConstraintsEvaluateIndependently() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(6000);
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        int pageCountViolations = 0;
        for (ConstraintViolation<FullBean> v : violations) {
            if ("pageCount".equals(v.getPropertyPath().toString())) {
                pageCountViolations++;
            }
        }
        assertEquals(1, pageCountViolations);
    }

    private <T> Set<String> violationPaths(Set<ConstraintViolation<T>> violations) {
        Set<String> paths = new HashSet<>();
        for (ConstraintViolation<T> v : violations) {
            paths.add(v.getPropertyPath().toString());
        }
        return paths;
    }
}
