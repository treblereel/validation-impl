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
import org.junit.Test;
import jakarta.validation.ConstraintViolation;
import org.treblereel.gwt.jakarta.validation.processor.beans.TestValidatorFactoryImpl;
import org.treblereel.gwt.jakarta.validation.processor.beans.hierarchy.Employee;
import org.treblereel.gwt.jakarta.validation.processor.beans.hierarchy.EmployeeValidator;
import org.treblereel.gwt.jakarta.validation.processor.beans.hierarchy.ExtendedDefault;
import org.treblereel.gwt.jakarta.validation.processor.beans.hierarchy.Manager;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

@J2clTestInput(HierarchyValidatorTest.class)
public class HierarchyValidatorTest {

    private static Set<String> paths(Set<? extends ConstraintViolation<?>> violations) {
        Set<String> result = new HashSet<>();
        for (ConstraintViolation<?> v : violations) {
            result.add(v.getPropertyPath().toString());
        }
        return result;
    }

    private static Employee validEmployee() {
        Employee employee = new Employee();
        employee.setId("1");
        employee.setName("Ann");
        employee.setCode("ABC");
        return employee;
    }

    @Test
    public void testInheritedConstraintIsValidated() {
        Employee employee = validEmployee();
        employee.setId(null);
        assertEquals(new HashSet<>(Arrays.asList("id")), paths(EmployeeValidator.INSTANCE.validate(employee)));
    }

    @Test
    public void testValidEmployeePasses() {
        assertTrue(EmployeeValidator.INSTANCE.validate(validEmployee()).isEmpty());
    }

    @Test
    public void testStandardValidatorReportsDefaultMessage() {
        Employee employee = validEmployee();
        employee.setCode("abc");
        Set<ConstraintViolation<Employee>> violations = EmployeeValidator.INSTANCE.validate(employee);
        assertEquals(1, violations.size());
        ConstraintViolation<Employee> violation = violations.iterator().next();
        assertEquals("code", violation.getPropertyPath().toString());
        assertEquals("must be upper case", violation.getMessage());
    }

    @Test
    public void testStandardValidatorReplacesDefaultWithCustomTemplate() {
        Employee employee = validEmployee();
        employee.setCode("AB1");
        Set<ConstraintViolation<Employee>> violations = EmployeeValidator.INSTANCE.validate(employee);
        assertEquals(1, violations.size());
        ConstraintViolation<Employee> violation = violations.iterator().next();
        assertEquals("letters only, at most 4", violation.getMessage());
        assertEquals("letters only, at most {max}", violation.getMessageTemplate());
    }

    @Test
    public void testGroupExtendingDefaultValidatesDefaultConstraints() {
        Employee employee = new Employee();
        assertEquals(new HashSet<>(Arrays.asList("id", "name")),
                paths(EmployeeValidator.INSTANCE.validate(employee, ExtendedDefault.class)));
    }

    @Test
    public void testFactoryUsesSubclassValidator() {
        Manager manager = new Manager();
        manager.setId("1");
        manager.setName("Bob");
        Set<ConstraintViolation<Manager>> violations = TestValidatorFactoryImpl.INSTANCE.validate(manager);
        assertEquals(new HashSet<>(Arrays.asList("department")), paths(violations));
    }

    @Test
    public void testFactoryStillValidatesSuperclassBeans() {
        Employee employee = validEmployee();
        employee.setName(" ");
        assertEquals(new HashSet<>(Arrays.asList("name")), paths(TestValidatorFactoryImpl.INSTANCE.validate(employee)));
    }
}
