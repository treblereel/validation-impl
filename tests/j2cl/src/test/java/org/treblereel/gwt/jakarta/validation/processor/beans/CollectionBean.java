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

package org.treblereel.gwt.jakarta.validation.processor.beans;

import jakarta.validation.constraints.*;
import org.treblereel.gwt.jakarta.validation.Validatable;

import java.util.List;
import java.util.Map;

@Validatable
public class CollectionBean {

    @NotEmpty
    private List<String> items;

    @Size(min = 1, max = 10)
    private Map<String, String> metadata;

    @NotEmpty
    private String[] tags;

    public List<String> getItems() { return items; }
    public void setItems(List<String> items) { this.items = items; }

    public Map<String, String> getMetadata() { return metadata; }
    public void setMetadata(Map<String, String> metadata) { this.metadata = metadata; }

    public String[] getTags() { return tags; }
    public void setTags(String[] tags) { this.tags = tags; }
}