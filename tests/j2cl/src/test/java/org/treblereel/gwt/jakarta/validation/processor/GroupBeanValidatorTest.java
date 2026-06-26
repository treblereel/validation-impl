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
import jakarta.validation.ConstraintViolation;
import jakarta.validation.groups.Default;
import org.junit.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.groups.CreateGroup;
import org.treblereel.gwt.jakarta.validation.processor.beans.groups.GroupBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.groups.GroupBeanValidator;
import org.treblereel.gwt.jakarta.validation.processor.beans.groups.UpdateGroup;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

@J2clTestInput(GroupBeanValidatorTest.class)
public class GroupBeanValidatorTest {

    private final GroupBeanValidator validator = GroupBeanValidator.INSTANCE;

    @Test
    public void testDefaultGroupValidatesOnlyId() {
        GroupBean bean = new GroupBean();
        Set<ConstraintViolation<GroupBean>> violations = validator.validate(bean);
        assertEquals(1, violations.size());
        assertEquals("id", violations.iterator().next().getPropertyPath().toString());
    }

    @Test
    public void testCreateGroupValidatesNameAndCreatedBy() {
        GroupBean bean = new GroupBean();
        Set<ConstraintViolation<GroupBean>> violations = validator.validate(bean, CreateGroup.class);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertEquals(Set.of("name", "createdBy"), paths);
    }

    @Test
    public void testUpdateGroupValidatesNameAndReason() {
        GroupBean bean = new GroupBean();
        bean.setReason("short");
        Set<ConstraintViolation<GroupBean>> violations = validator.validate(bean, UpdateGroup.class);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertEquals(Set.of("name", "reason"), paths);
    }

    @Test
    public void testMultipleGroupsCombined() {
        GroupBean bean = new GroupBean();
        bean.setReason("short");
        Set<ConstraintViolation<GroupBean>> violations =
                validator.validate(bean, CreateGroup.class, UpdateGroup.class);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertEquals(Set.of("name", "createdBy", "reason"), paths);
    }

    @Test
    public void testDefaultPlusCreateGroupValidatesIdNameCreatedBy() {
        GroupBean bean = new GroupBean();
        Set<ConstraintViolation<GroupBean>> violations =
                validator.validate(bean, Default.class, CreateGroup.class);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertEquals(Set.of("id", "name", "createdBy"), paths);
    }

    @Test
    public void testValidBeanPassesAllGroups() {
        GroupBean bean = new GroupBean();
        bean.setId("1");
        bean.setName("Test");
        bean.setCreatedBy("admin");
        bean.setReason("This is a long enough reason for update");
        Set<ConstraintViolation<GroupBean>> violations =
                validator.validate(bean, Default.class, CreateGroup.class, UpdateGroup.class);
        assertTrue(violations.isEmpty());
    }

    @Test
    public void testCreateGroupDoesNotValidateIdOrReason() {
        GroupBean bean = new GroupBean();
        bean.setName("Test");
        bean.setCreatedBy("admin");
        Set<ConstraintViolation<GroupBean>> violations =
                validator.validate(bean, CreateGroup.class);
        assertTrue(violations.isEmpty());
    }
}
