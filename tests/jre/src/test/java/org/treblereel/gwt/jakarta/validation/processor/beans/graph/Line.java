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
package org.treblereel.gwt.jakarta.validation.processor.beans.graph;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class Line {

    @NotNull
    private String sku;

    @Min(1)
    private int qty = 1;

    public Line() {
    }

    public Line(String sku, int qty) {
        this.sku = sku;
        this.qty = qty;
    }

    public String getSku() { return sku; }
    public int getQty() { return qty; }
}
