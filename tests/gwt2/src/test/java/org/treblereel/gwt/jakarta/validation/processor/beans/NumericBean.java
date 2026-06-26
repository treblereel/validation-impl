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

@Validatable
public class NumericBean {

    @DecimalMin("10.5")
    @DecimalMax("999.99")
    private double price;

    @Positive
    private int quantity;

    @PositiveOrZero
    private long balance;

    @Negative
    private double temperature;

    @NegativeOrZero
    private int offset;

    @Digits(integer = 5, fraction = 2)
    private double amount;

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public long getBalance() { return balance; }
    public void setBalance(long balance) { this.balance = balance; }

    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }

    public int getOffset() { return offset; }
    public void setOffset(int offset) { this.offset = offset; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
}