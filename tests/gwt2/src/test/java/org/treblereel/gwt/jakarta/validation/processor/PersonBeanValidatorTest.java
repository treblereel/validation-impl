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
import jakarta.validation.Validator;
import org.treblereel.gwt.jakarta.validation.processor.beans.Address;
import org.treblereel.gwt.jakarta.validation.processor.beans.PersonBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.PersonBeanValidator;

import java.util.HashSet;
import java.util.Set;

public class PersonBeanValidatorTest extends GWTTestCase {

    private final PersonBeanValidator validator = PersonBeanValidator.INSTANCE;

    @Override
    public String getModuleName() {
        return "org.treblereel.gwt.jakarta.validation.ValidationTest";
    }

    public void testValidPersonWithValidAddress() {
        PersonBean person = createValidPerson();
        Set<ConstraintViolation<PersonBean>> violations = validator.validate(person);
        assertTrue(violations.isEmpty());
    }

    public void testNullAddressIsValid() {
        PersonBean person = new PersonBean();
        person.setName("John");
        person.setAddress(null);
        Set<ConstraintViolation<PersonBean>> violations = validator.validate(person);
        assertTrue(violations.isEmpty());
    }

    public void testNullNameProducesViolation() {
        PersonBean person = createValidPerson();
        person.setName(null);
        Set<ConstraintViolation<PersonBean>> violations = validator.validate(person);
        assertEquals(1, violations.size());
        ConstraintViolation<PersonBean> v = violations.iterator().next();
        assertEquals("name", v.getPropertyPath().toString());
        assertEquals("must not be null", v.getMessage());
    }

    public void testInvalidAddressProducesNestedPathViolations() {
        PersonBean person = new PersonBean();
        person.setName("John");
        Address address = new Address();
        address.setStreet("");
        address.setCity("");
        address.setZipCode("123");
        person.setAddress(address);

        Set<ConstraintViolation<PersonBean>> violations = validator.validate(person);
        assertEquals(3, violations.size());

        Set<String> paths = violationPaths(violations);
        assertTrue(paths.contains("address.street"));
        assertTrue(paths.contains("address.city"));
        assertTrue(paths.contains("address.zipCode"));
    }

    public void testBothPersonAndAddressViolationsAppearTogether() {
        PersonBean person = new PersonBean();
        person.setName(null);
        Address address = new Address();
        address.setStreet("");
        address.setCity("Valid");
        address.setZipCode("12345");
        person.setAddress(address);

        Set<ConstraintViolation<PersonBean>> violations = validator.validate(person);
        assertEquals(2, violations.size());

        Set<String> paths = violationPaths(violations);
        assertTrue(paths.contains("name"));
        assertTrue(paths.contains("address.street"));
    }

    public void testCascadedViolationRootBeanIsPersonNotAddress() {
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

    public void testValidatorImplementsJakartaValidator() {
        assertTrue(validator instanceof Validator);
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

    private <T> Set<String> violationPaths(Set<ConstraintViolation<T>> violations) {
        Set<String> paths = new HashSet<>();
        for (ConstraintViolation<T> v : violations) {
            paths.add(v.getPropertyPath().toString());
        }
        return paths;
    }
}
