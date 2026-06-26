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

package org.treblereel.gwt.jakarta.validation.processor.beans.custom;

import org.treblereel.gwt.jakarta.validation.Validatable;

@Validatable
public class CustomConstraintBean {

    @PhoneNumber
    private String phone;

    @PhoneNumber(regexp = "^\\d{3}-\\d{3}-\\d{4}$", message = "must be in format XXX-XXX-XXXX")
    private String usPhone;

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getUsPhone() { return usPhone; }
    public void setUsPhone(String usPhone) { this.usPhone = usPhone; }
}