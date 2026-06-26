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
import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.CollectionBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.CollectionBeanValidator;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

@J2clTestInput(CollectionBeanValidatorTest.class)
public class CollectionBeanValidatorTest {

    private CollectionBean bean;

    @Before
    public void setUp() {
        bean = new CollectionBean();
        bean.setItems(List.of("item1"));
        bean.setMetadata(Map.of("key", "value"));
        bean.setTags(new String[]{"tag1"});
    }

    @Test
    public void testValidBeanProducesNoViolations() {
        assertTrue(CollectionBeanValidator.INSTANCE.validate(bean).isEmpty());
    }

    @Test
    public void testEmptyItemsListViolatesNotEmpty() {
        bean.setItems(Collections.emptyList());
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("items"));
    }

    @Test
    public void testMapTooLargeViolatesSize() {
        Map<String, String> large = new HashMap<>();
        for (int i = 0; i < 11; i++) {
            large.put("k" + i, "v" + i);
        }
        bean.setMetadata(large);
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("metadata"));
    }

    @Test
    public void testEmptyTagsArrayViolatesNotEmpty() {
        bean.setTags(new String[]{});
        Set<String> paths = violationPaths();
        assertTrue(paths.contains("tags"));
    }

    private Set<String> violationPaths() {
        return CollectionBeanValidator.INSTANCE.validate(bean).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
