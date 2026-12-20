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

package org.treblereel.gwt.jakarta.validation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.groups.Default;

/**
 * State of one {@code validate(...)} call shared by every validator in the object graph:
 * the root bean, the active groups, the collected violations and the beans currently being
 * validated (used to stop at cycles).
 *
 * @param <R> type of the root bean
 */
public final class ValidationContext<R> {

    private final R rootBean;
    private final Set<Class<?>> groups;
    private final Set<ConstraintViolation<R>> violations = new HashSet<>();
    /** Beans on the current navigation path, compared by identity. */
    private final List<Object> path = new ArrayList<>();
    private final boolean executable;
    private final Object[] executableParameters;
    private final Object executableReturnValue;

    public ValidationContext(R rootBean, Set<Class<?>> groups) {
        this(rootBean, groups, false, null, null);
    }

    private ValidationContext(R rootBean, Set<Class<?>> groups, boolean executable,
                              Object[] executableParameters, Object executableReturnValue) {
        this.rootBean = rootBean;
        this.groups = groups;
        this.executable = executable;
        this.executableParameters = executableParameters;
        this.executableReturnValue = executableReturnValue;
    }

    /** The context of the validation of the arguments of a call of a method of {@code bean}. */
    public static <R> ValidationContext<R> forParameters(R bean, Object[] parameters) {
        return new ValidationContext<>(bean, defaultGroup(), true, parameters, null);
    }

    /** The context of the validation of the value a method of {@code bean} returned. */
    public static <R> ValidationContext<R> forReturnValue(R bean, Object returnValue) {
        return new ValidationContext<>(bean, defaultGroup(), true, null, returnValue);
    }

    private static Set<Class<?>> defaultGroup() {
        Set<Class<?>> groups = new HashSet<>();
        groups.add(Default.class);
        return groups;
    }

    public boolean isActive(Class<?> group) {
        return groups.contains(group);
    }

    public void addViolation(String message, String messageTemplate, PropertyPathImpl propertyPath,
                             Object invalidValue, Object leafBean) {
        violations.add(executable
                ? ConstraintViolationImpl.ofExecutable(message, messageTemplate, propertyPath,
                        invalidValue, rootBean, leafBean, executableParameters, executableReturnValue)
                : ConstraintViolationImpl.of(message, messageTemplate, propertyPath, invalidValue,
                        rootBean, leafBean));
    }

    /** Throws the violations collected so far, if any, as a {@link ConstraintViolationException}. */
    public void throwIfInvalid() {
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(new HashSet<>(violations));
        }
    }

    public Set<ConstraintViolation<R>> getViolations() {
        return violations;
    }

    /**
     * Enters a bean; returns false if it is already being validated higher up the current
     * path (a cycle), in which case it must be skipped. Every successful call is paired with
     * {@link #leave()}. The same instance reached through a different path is validated again,
     * as the specification requires.
     */
    boolean enter(Object bean) {
        for (Object ancestor : path) {
            if (ancestor == bean) {
                return false;
            }
        }
        path.add(bean);
        return true;
    }

    void leave() {
        path.remove(path.size() - 1);
    }
}
