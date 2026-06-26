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
import jakarta.validation.groups.Default;
import org.treblereel.gwt.jakarta.validation.processor.beans.groups.CreateGroup;
import org.treblereel.gwt.jakarta.validation.processor.beans.groups.GroupBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.groups.GroupBeanValidator;
import org.treblereel.gwt.jakarta.validation.processor.beans.groups.UpdateGroup;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class GroupBeanValidatorTest extends GWTTestCase {

    private final GroupBeanValidator validator = GroupBeanValidator.INSTANCE;

    @Override
    public String getModuleName() {
        return "org.treblereel.gwt.jakarta.validation.ValidationTest";
    }

    public void testDefaultGroupValidatesOnlyId() {
        GroupBean bean = new GroupBean();
        Set<ConstraintViolation<GroupBean>> violations = validator.validate(bean);
        assertEquals(1, violations.size());
        assertEquals("id", violations.iterator().next().getPropertyPath().toString());
    }

    public void testCreateGroupValidatesNameAndCreatedBy() {
        GroupBean bean = new GroupBean();
        Set<ConstraintViolation<GroupBean>> violations = validator.validate(bean, CreateGroup.class);
        Set<String> paths = violationPaths(violations);
        Set<String> expected = new HashSet<>(Arrays.asList("name", "createdBy"));
        assertEquals(expected, paths);
    }

    public void testUpdateGroupValidatesNameAndReason() {
        GroupBean bean = new GroupBean();
        bean.setReason("short");
        Set<ConstraintViolation<GroupBean>> violations = validator.validate(bean, UpdateGroup.class);
        Set<String> paths = violationPaths(violations);
        Set<String> expected = new HashSet<>(Arrays.asList("name", "reason"));
        assertEquals(expected, paths);
    }

    public void testMultipleGroupsCombined() {
        GroupBean bean = new GroupBean();
        bean.setReason("short");
        Set<ConstraintViolation<GroupBean>> violations =
                validator.validate(bean, CreateGroup.class, UpdateGroup.class);
        Set<String> paths = violationPaths(violations);
        Set<String> expected = new HashSet<>(Arrays.asList("name", "createdBy", "reason"));
        assertEquals(expected, paths);
    }

    public void testDefaultPlusCreateGroupValidatesIdNameCreatedBy() {
        GroupBean bean = new GroupBean();
        Set<ConstraintViolation<GroupBean>> violations =
                validator.validate(bean, Default.class, CreateGroup.class);
        Set<String> paths = violationPaths(violations);
        Set<String> expected = new HashSet<>(Arrays.asList("id", "name", "createdBy"));
        assertEquals(expected, paths);
    }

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

    public void testCreateGroupDoesNotValidateIdOrReason() {
        GroupBean bean = new GroupBean();
        bean.setName("Test");
        bean.setCreatedBy("admin");
        Set<ConstraintViolation<GroupBean>> violations =
                validator.validate(bean, CreateGroup.class);
        assertTrue(violations.isEmpty());
    }

    private <T> Set<String> violationPaths(Set<ConstraintViolation<T>> violations) {
        Set<String> paths = new HashSet<>();
        for (ConstraintViolation<T> v : violations) {
            paths.add(v.getPropertyPath().toString());
        }
        return paths;
    }
}
