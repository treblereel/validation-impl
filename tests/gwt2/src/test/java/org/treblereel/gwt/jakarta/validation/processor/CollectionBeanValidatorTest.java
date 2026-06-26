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
import org.treblereel.gwt.jakarta.validation.processor.beans.CollectionBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.CollectionBeanValidator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class CollectionBeanValidatorTest extends GWTTestCase {

    private CollectionBean bean;

    @Override
    public String getModuleName() {
        return "org.treblereel.gwt.jakarta.validation.ValidationTest";
    }

    @Override
    protected void gwtSetUp() {
        bean = new CollectionBean();
        ArrayList<String> items = new ArrayList<>();
        items.add("item1");
        bean.setItems(items);
        HashMap<String, String> metadata = new HashMap<>();
        metadata.put("key", "value");
        bean.setMetadata(metadata);
        bean.setTags(new String[]{"tag1"});
    }

    public void testValidBeanProducesNoViolations() {
        assertTrue(CollectionBeanValidator.INSTANCE.validate(bean).isEmpty());
    }

    public void testEmptyItemsListViolatesNotEmpty() {
        bean.setItems(Collections.<String>emptyList());
        assertTrue(violationPaths().contains("items"));
    }

    public void testMapTooLargeViolatesSize() {
        Map<String, String> large = new HashMap<>();
        for (int i = 0; i < 11; i++) {
            large.put("k" + i, "v" + i);
        }
        bean.setMetadata(large);
        assertTrue(violationPaths().contains("metadata"));
    }

    public void testEmptyTagsArrayViolatesNotEmpty() {
        bean.setTags(new String[]{});
        assertTrue(violationPaths().contains("tags"));
    }

    private Set<String> violationPaths() {
        Set<String> paths = new HashSet<>();
        for (ConstraintViolation<CollectionBean> v : CollectionBeanValidator.INSTANCE.validate(bean)) {
            paths.add(v.getPropertyPath().toString());
        }
        return paths;
    }
}
