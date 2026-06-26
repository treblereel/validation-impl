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
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.Address;
import org.treblereel.gwt.jakarta.validation.processor.beans.PersonBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.PersonBeanValidator;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PersonBeanValidatorTest {

    private final PersonBeanValidator validator = PersonBeanValidator.INSTANCE;

    @Test
    void validPersonWithValidAddress() {
        PersonBean person = createValidPerson();
        Set<ConstraintViolation<PersonBean>> violations = validator.validate(person);
        assertTrue(violations.isEmpty());
    }

    @Test
    void nullAddressIsValid() {
        PersonBean person = new PersonBean();
        person.setName("John");
        person.setAddress(null);
        Set<ConstraintViolation<PersonBean>> violations = validator.validate(person);
        assertTrue(violations.isEmpty());
    }

    @Test
    void nullNameProducesViolation() {
        PersonBean person = createValidPerson();
        person.setName(null);
        Set<ConstraintViolation<PersonBean>> violations = validator.validate(person);
        assertEquals(1, violations.size());
        ConstraintViolation<PersonBean> v = violations.iterator().next();
        assertEquals("name", v.getPropertyPath().toString());
        assertEquals("must not be null", v.getMessage());
    }

    @Test
    void invalidAddressProducesNestedPathViolations() {
        PersonBean person = new PersonBean();
        person.setName("John");
        Address address = new Address();
        address.setStreet("");
        address.setCity("");
        address.setZipCode("123");
        person.setAddress(address);

        Set<ConstraintViolation<PersonBean>> violations = validator.validate(person);
        assertEquals(3, violations.size());

        assertTrue(violations.stream().anyMatch(
                v -> v.getPropertyPath().toString().equals("address.street")));
        assertTrue(violations.stream().anyMatch(
                v -> v.getPropertyPath().toString().equals("address.city")));
        assertTrue(violations.stream().anyMatch(
                v -> v.getPropertyPath().toString().equals("address.zipCode")));
    }

    @Test
    void bothPersonAndAddressViolationsAppearTogether() {
        PersonBean person = new PersonBean();
        person.setName(null);
        Address address = new Address();
        address.setStreet("");
        address.setCity("Valid");
        address.setZipCode("12345");
        person.setAddress(address);

        Set<ConstraintViolation<PersonBean>> violations = validator.validate(person);
        assertEquals(2, violations.size());

        assertTrue(violations.stream().anyMatch(
                v -> v.getPropertyPath().toString().equals("name")));
        assertTrue(violations.stream().anyMatch(
                v -> v.getPropertyPath().toString().equals("address.street")));
    }

    @Test
    void cascadedViolationRootBeanIsPersonNotAddress() {
        PersonBean person = new PersonBean();
        person.setName("John");
        Address address = new Address();
        address.setStreet("");
        address.setCity("Valid");
        address.setZipCode("12345");
        person.setAddress(address);

        Set<ConstraintViolation<PersonBean>> violations = validator.validate(person);
        assertEquals(1, violations.size());
        ConstraintViolation<PersonBean> v = violations.iterator().next();
        assertSame(person, v.getRootBean());
    }

    @Test
    void validatorImplementsJakartaValidator() {
        assertInstanceOf(Validator.class, validator);
    }

    private PersonBean createValidPerson() {
        PersonBean person = new PersonBean();
        person.setName("John");
        Address address = new Address();
        address.setStreet("123 Main St");
        address.setCity("Springfield");
        address.setZipCode("62701");
        person.setAddress(address);
        return person;
    }
}
