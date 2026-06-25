# Core Validation Pipeline Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a compile-time annotation processor that generates J2CL/GWT-compatible validators for beans annotated with `@Validatable`, supporting all 18 standard Jakarta Validation constraint annotations.

**Architecture:** Two-module Maven project. `common` holds runtime annotations, constraint validators, and violation types. `processor` holds the annotation processor, Freemarker templates, and code generators. The processor scans `@Validatable` bean fields for constraint annotations, finds matching getters, and generates per-bean validator classes + a factory implementation for `@ValidatorFactory`-annotated interfaces.

**Tech Stack:** Java 21, Maven, JUnit 5.14.4, Freemarker 2.3.30, Google Auto Service 1.1.1, jakarta4g-validation-api 4.0.0.1

## Global Constraints

- Package: `org.treblereel.gwt.jakarta.validation`
- Constraint validators package: `org.treblereel.gwt.jakarta.validation.constraints`
- Processor package: `org.treblereel.gwt.jakarta.validation.processor`
- All runtime code must be J2CL/GWT compatible: no reflection, no `BigDecimal`/`BigInteger`, no JVM-only APIs
- All constraint validators accept `Object` parameter in `isValid()` and handle type checking internally
- All validators return `true` for `null` input, except `NotNullValidator`, `NotEmptyValidator`, `NotBlankValidator`
- Constraint annotations are placed on fields; generated code accesses values via getters
- Generated validator class name: `{BeanName}Validator` in the same package as the bean
- Generated factory class name: `{InterfaceName}Impl` in the same package as the annotated interface

## File Structure

### `common` module — runtime types

```
common/src/main/java/org/treblereel/gwt/jakarta/validation/
├── Validatable.java                    — marker annotation for beans
├── ValidatorFactory.java               — marker annotation for factory interface
├── ConstraintViolationImpl.java        — implements jakarta.validation.ConstraintViolation
└── PropertyPathImpl.java              — implements jakarta.validation.Path

common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/
├── NotNullValidator.java
├── NullValidator.java
├── AssertTrueValidator.java
├── AssertFalseValidator.java
├── NotBlankValidator.java
├── NotEmptyValidator.java
├── PatternValidator.java
├── EmailValidator.java
├── MinValidator.java
├── MaxValidator.java
├── DecimalMinValidator.java
├── DecimalMaxValidator.java
├── PositiveValidator.java
├── PositiveOrZeroValidator.java
├── NegativeValidator.java
├── NegativeOrZeroValidator.java
├── DigitsValidator.java
└── SizeValidator.java
```

### `processor` module — compile-time processor

```
processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/
├── ValidationProcessor.java            — @AutoService entry point
├── AptContext.java                     — processing environment holder
├── BeanInfo.java                       — metadata for one @Validatable bean
├── PropertyInfo.java                   — metadata for one constrained property
├── ConstraintInfo.java                 — metadata for one constraint on a property
├── ConstraintValidatorRegistry.java    — maps annotation → validator class + init params
├── ValidatableGenerator.java           — generates per-bean validators
└── ValidatorFactoryGenerator.java      — generates factory implementation

processor/src/main/resources/templates/
├── validator.ftl                       — per-bean validator template
└── factory.ftl                         — factory implementation template
```

---

### Task 1: Annotations + Runtime Support

**Files:**
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/Validatable.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/ValidatorFactory.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/PropertyPathImpl.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/ConstraintViolationImpl.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/PropertyPathImplTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/ConstraintViolationImplTest.java`
- Delete: `common/src/main/java/org/treblereel/gwt/jakarta/validation/.gitkeep`
- Delete: `common/src/test/java/org/treblereel/gwt/jakarta/validation/.gitkeep`

**Interfaces:**
- Consumes: `jakarta.validation.ConstraintViolation`, `jakarta.validation.Path`, `jakarta.validation.ElementKind` from jakarta4g-validation-api
- Produces: `Validatable` annotation, `ValidatorFactory` annotation, `ConstraintViolationImpl.of(String messageTemplate, String propertyPath, Object invalidValue, T rootBean)`, `PropertyPathImpl(String propertyName)`

- [ ] **Step 1: Write failing tests for PropertyPathImpl**

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/PropertyPathImplTest.java
package org.treblereel.gwt.jakarta.validation;

import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;

import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.*;

class PropertyPathImplTest {

    @Test
    void toStringReturnsPropertyName() {
        PropertyPathImpl path = new PropertyPathImpl("title");
        assertEquals("title", path.toString());
    }

    @Test
    void iteratorReturnsSingleNode() {
        PropertyPathImpl path = new PropertyPathImpl("author");
        Iterator<Path.Node> iterator = path.iterator();
        assertTrue(iterator.hasNext());
        Path.Node node = iterator.next();
        assertEquals("author", node.getName());
        assertEquals(ElementKind.PROPERTY, node.getKind());
        assertFalse(node.isInIterable());
        assertNull(node.getIndex());
        assertNull(node.getKey());
        assertFalse(iterator.hasNext());
    }
}
```

- [ ] **Step 2: Write failing tests for ConstraintViolationImpl**

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/ConstraintViolationImplTest.java
package org.treblereel.gwt.jakarta.validation;

import jakarta.validation.ConstraintViolation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConstraintViolationImplTest {

    @Test
    void ofCreatesViolationWithCorrectFields() {
        ConstraintViolation<String> violation = ConstraintViolationImpl.of(
                "{jakarta.validation.constraints.NotNull.message}",
                "name", null, "rootBean");
        assertEquals("{jakarta.validation.constraints.NotNull.message}", violation.getMessageTemplate());
        assertEquals("{jakarta.validation.constraints.NotNull.message}", violation.getMessage());
        assertEquals("name", violation.getPropertyPath().toString());
        assertNull(violation.getInvalidValue());
        assertEquals("rootBean", violation.getRootBean());
        assertEquals(String.class, violation.getRootBeanClass());
    }

    @Test
    void leafBeanReturnsSameAsRootBean() {
        ConstraintViolation<String> violation = ConstraintViolationImpl.of(
                "msg", "prop", "invalid", "root");
        assertEquals("root", violation.getLeafBean());
    }

    @Test
    void rootBeanClassReturnsNullWhenRootBeanIsNull() {
        ConstraintViolation<String> violation = ConstraintViolationImpl.of(
                "msg", "prop", "val", null);
        assertNull(violation.getRootBeanClass());
    }
}
```

- [ ] **Step 3: Run tests to verify they fail**

Run: `mvn test -pl common -q`
Expected: FAIL — classes do not exist yet

- [ ] **Step 4: Implement annotations and runtime classes**

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/Validatable.java
package org.treblereel.gwt.jakarta.validation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Validatable {
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/ValidatorFactory.java
package org.treblereel.gwt.jakarta.validation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidatorFactory {
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/PropertyPathImpl.java
package org.treblereel.gwt.jakarta.validation;

import jakarta.validation.ElementKind;
import jakarta.validation.Path;

import java.util.Collections;
import java.util.Iterator;

public class PropertyPathImpl implements Path {

    private final String propertyName;

    public PropertyPathImpl(String propertyName) {
        this.propertyName = propertyName;
    }

    @Override
    public Iterator<Node> iterator() {
        Node node = new PropertyNodeImpl(propertyName);
        return Collections.<Node>singletonList(node).iterator();
    }

    @Override
    public String toString() {
        return propertyName;
    }

    private static class PropertyNodeImpl implements Path.PropertyNode {

        private final String name;

        PropertyNodeImpl(String name) {
            this.name = name;
        }

        @Override
        public String getName() { return name; }

        @Override
        public boolean isInIterable() { return false; }

        @Override
        public Integer getIndex() { return null; }

        @Override
        public Object getKey() { return null; }

        @Override
        public ElementKind getKind() { return ElementKind.PROPERTY; }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends Path.Node> T as(Class<T> nodeType) {
            return nodeType.cast(this);
        }

        @Override
        public Class<?> getContainerClass() { return null; }

        @Override
        public Integer getTypeArgumentIndex() { return null; }

        @Override
        public String toString() { return name; }
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/ConstraintViolationImpl.java
package org.treblereel.gwt.jakarta.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import jakarta.validation.metadata.ConstraintDescriptor;

public class ConstraintViolationImpl<T> implements ConstraintViolation<T> {

    private final String messageTemplate;
    private final Path propertyPath;
    private final Object invalidValue;
    private final T rootBean;

    private ConstraintViolationImpl(String messageTemplate, Path propertyPath,
                                     Object invalidValue, T rootBean) {
        this.messageTemplate = messageTemplate;
        this.propertyPath = propertyPath;
        this.invalidValue = invalidValue;
        this.rootBean = rootBean;
    }

    public static <T> ConstraintViolationImpl<T> of(String messageTemplate,
                                                     String propertyPath,
                                                     Object invalidValue,
                                                     T rootBean) {
        return new ConstraintViolationImpl<>(messageTemplate,
                new PropertyPathImpl(propertyPath), invalidValue, rootBean);
    }

    @Override
    public String getMessage() { return messageTemplate; }

    @Override
    public String getMessageTemplate() { return messageTemplate; }

    @Override
    public T getRootBean() { return rootBean; }

    @Override
    @SuppressWarnings("unchecked")
    public Class<T> getRootBeanClass() {
        return rootBean != null ? (Class<T>) rootBean.getClass() : null;
    }

    @Override
    public Object getLeafBean() { return rootBean; }

    @Override
    public Object[] getExecutableParameters() { return null; }

    @Override
    public Object getExecutableReturnValue() { return null; }

    @Override
    public Path getPropertyPath() { return propertyPath; }

    @Override
    public Object getInvalidValue() { return invalidValue; }

    @Override
    public ConstraintDescriptor<?> getConstraintDescriptor() { return null; }

    @Override
    public <U> U unwrap(Class<U> type) {
        throw new jakarta.validation.ValidationException("Unwrap not supported");
    }
}
```

- [ ] **Step 5: Run tests to verify they pass**

Run: `mvn test -pl common -q`
Expected: PASS — all tests green

- [ ] **Step 6: Delete .gitkeep files and commit**

```bash
rm -f common/src/main/java/org/treblereel/gwt/jakarta/validation/.gitkeep
rm -f common/src/test/java/org/treblereel/gwt/jakarta/validation/.gitkeep
git add common/src/main/java/org/treblereel/gwt/jakarta/validation/ common/src/test/java/org/treblereel/gwt/jakarta/validation/
git commit -m "feat: add @Validatable, @ValidatorFactory annotations and runtime support

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```

---

### Task 2: Simple Constraint Validators (7)

NotNull, Null, AssertTrue, AssertFalse, NotBlank, Pattern, Email

**Files:**
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NotNullValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NullValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/AssertTrueValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/AssertFalseValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NotBlankValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/PatternValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/EmailValidator.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NotNullValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NullValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/AssertTrueValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/AssertFalseValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NotBlankValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/PatternValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/EmailValidatorTest.java`

**Interfaces:**
- Consumes: nothing from earlier tasks
- Produces: `NotNullValidator.isValid(Object)`, `NullValidator.isValid(Object)`, `AssertTrueValidator.isValid(Object)`, `AssertFalseValidator.isValid(Object)`, `NotBlankValidator.isValid(Object)`, `PatternValidator.initialize(String regexp)` + `isValid(Object)`, `EmailValidator.isValid(Object)`

- [ ] **Step 1: Write all failing tests**

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NotNullValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NotNullValidatorTest {
    private final NotNullValidator validator = new NotNullValidator();

    @Test void nullReturnsFalse() { assertFalse(validator.isValid(null)); }
    @Test void nonNullReturnsTrue() { assertTrue(validator.isValid("hello")); }
    @Test void emptyStringReturnsTrue() { assertTrue(validator.isValid("")); }
    @Test void zeroReturnsTrue() { assertTrue(validator.isValid(0)); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NullValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NullValidatorTest {
    private final NullValidator validator = new NullValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void nonNullReturnsFalse() { assertFalse(validator.isValid("hello")); }
    @Test void emptyStringReturnsFalse() { assertFalse(validator.isValid("")); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/AssertTrueValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AssertTrueValidatorTest {
    private final AssertTrueValidator validator = new AssertTrueValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void trueReturnsTrue() { assertTrue(validator.isValid(Boolean.TRUE)); }
    @Test void falseReturnsFalse() { assertFalse(validator.isValid(Boolean.FALSE)); }
    @Test void nonBooleanReturnsTrue() { assertTrue(validator.isValid("string")); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/AssertFalseValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AssertFalseValidatorTest {
    private final AssertFalseValidator validator = new AssertFalseValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void falseReturnsTrue() { assertTrue(validator.isValid(Boolean.FALSE)); }
    @Test void trueReturnsFalse() { assertFalse(validator.isValid(Boolean.TRUE)); }
    @Test void nonBooleanReturnsTrue() { assertTrue(validator.isValid("string")); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NotBlankValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NotBlankValidatorTest {
    private final NotBlankValidator validator = new NotBlankValidator();

    @Test void nullReturnsFalse() { assertFalse(validator.isValid(null)); }
    @Test void emptyReturnsFalse() { assertFalse(validator.isValid("")); }
    @Test void blankReturnsFalse() { assertFalse(validator.isValid("   ")); }
    @Test void nonBlankReturnsTrue() { assertTrue(validator.isValid("hello")); }
    @Test void tabOnlyReturnsFalse() { assertFalse(validator.isValid("\t")); }
    @Test void nonCharSequenceReturnsTrue() { assertTrue(validator.isValid(42)); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/PatternValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PatternValidatorTest {
    private PatternValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PatternValidator();
        validator.initialize("\\d+");
    }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void matchingReturnsTrue() { assertTrue(validator.isValid("12345")); }
    @Test void nonMatchingReturnsFalse() { assertFalse(validator.isValid("abc")); }
    @Test void emptyReturnsFalse() { assertFalse(validator.isValid("")); }
    @Test void nonCharSequenceReturnsTrue() { assertTrue(validator.isValid(42)); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/EmailValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EmailValidatorTest {
    private final EmailValidator validator = new EmailValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void validEmailReturnsTrue() { assertTrue(validator.isValid("user@example.com")); }
    @Test void invalidEmailReturnsFalse() { assertFalse(validator.isValid("not-an-email")); }
    @Test void emptyReturnsFalse() { assertFalse(validator.isValid("")); }
    @Test void emailWithSubdomainReturnsTrue() { assertTrue(validator.isValid("a@b.c.com")); }
    @Test void nonCharSequenceReturnsTrue() { assertTrue(validator.isValid(42)); }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn test -pl common -q`
Expected: FAIL — validator classes do not exist

- [ ] **Step 3: Implement all 7 validators**

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NotNullValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class NotNullValidator {
    public boolean isValid(Object value) {
        return value != null;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NullValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class NullValidator {
    public boolean isValid(Object value) {
        return value == null;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/AssertTrueValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class AssertTrueValidator {
    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Boolean) return (Boolean) value;
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/AssertFalseValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class AssertFalseValidator {
    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Boolean) return !(Boolean) value;
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NotBlankValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class NotBlankValidator {
    public boolean isValid(Object value) {
        if (value == null) return false;
        if (value instanceof CharSequence) {
            return ((CharSequence) value).toString().trim().length() > 0;
        }
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/PatternValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

import java.util.regex.Pattern;

public class PatternValidator {
    private Pattern pattern;

    public void initialize(String regexp) {
        this.pattern = Pattern.compile(regexp);
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof CharSequence) {
            return pattern.matcher((CharSequence) value).matches();
        }
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/EmailValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

import java.util.regex.Pattern;

public class EmailValidator {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof CharSequence) {
            return EMAIL_PATTERN.matcher((CharSequence) value).matches();
        }
        return true;
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -pl common -q`
Expected: PASS — all tests green

- [ ] **Step 5: Commit**

```bash
git add common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/ common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/
git commit -m "feat: add simple constraint validators (NotNull, Null, AssertTrue/False, NotBlank, Pattern, Email)

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```

---

### Task 3: Numeric Constraint Validators (9)

Min, Max, DecimalMin, DecimalMax, Positive, PositiveOrZero, Negative, NegativeOrZero, Digits

**Files:**
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/MinValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/MaxValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/DecimalMinValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/DecimalMaxValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/PositiveValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/PositiveOrZeroValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NegativeValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NegativeOrZeroValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/DigitsValidator.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/MinValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/MaxValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/DecimalMinValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/DecimalMaxValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/PositiveValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/PositiveOrZeroValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NegativeValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NegativeOrZeroValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/DigitsValidatorTest.java`

**Interfaces:**
- Consumes: nothing from earlier tasks
- Produces: `MinValidator.initialize(long)` + `isValid(Object)`, `MaxValidator.initialize(long)` + `isValid(Object)`, `DecimalMinValidator.initialize(String, boolean)` + `isValid(Object)`, `DecimalMaxValidator.initialize(String, boolean)` + `isValid(Object)`, `PositiveValidator.isValid(Object)`, `PositiveOrZeroValidator.isValid(Object)`, `NegativeValidator.isValid(Object)`, `NegativeOrZeroValidator.isValid(Object)`, `DigitsValidator.initialize(int, int)` + `isValid(Object)`

- [ ] **Step 1: Write all failing tests**

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/MinValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MinValidatorTest {
    private MinValidator validator;

    @BeforeEach void setUp() { validator = new MinValidator(); validator.initialize(10L); }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void belowMinReturnsFalse() { assertFalse(validator.isValid(9)); }
    @Test void atMinReturnsTrue() { assertTrue(validator.isValid(10)); }
    @Test void aboveMinReturnsTrue() { assertTrue(validator.isValid(100)); }
    @Test void longBelowMinReturnsFalse() { assertFalse(validator.isValid(9L)); }
    @Test void longAtMinReturnsTrue() { assertTrue(validator.isValid(10L)); }
    @Test void nonNumberReturnsTrue() { assertTrue(validator.isValid("string")); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/MaxValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MaxValidatorTest {
    private MaxValidator validator;

    @BeforeEach void setUp() { validator = new MaxValidator(); validator.initialize(100L); }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void belowMaxReturnsTrue() { assertTrue(validator.isValid(50)); }
    @Test void atMaxReturnsTrue() { assertTrue(validator.isValid(100)); }
    @Test void aboveMaxReturnsFalse() { assertFalse(validator.isValid(101)); }
    @Test void nonNumberReturnsTrue() { assertTrue(validator.isValid("string")); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/DecimalMinValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DecimalMinValidatorTest {
    @Test void inclusiveBelowReturnsFalse() {
        DecimalMinValidator v = new DecimalMinValidator();
        v.initialize("10.5", true);
        assertFalse(v.isValid(10.4));
    }
    @Test void inclusiveAtReturnsTrue() {
        DecimalMinValidator v = new DecimalMinValidator();
        v.initialize("10.5", true);
        assertTrue(v.isValid(10.5));
    }
    @Test void exclusiveAtReturnsFalse() {
        DecimalMinValidator v = new DecimalMinValidator();
        v.initialize("10.5", false);
        assertFalse(v.isValid(10.5));
    }
    @Test void exclusiveAboveReturnsTrue() {
        DecimalMinValidator v = new DecimalMinValidator();
        v.initialize("10.5", false);
        assertTrue(v.isValid(10.6));
    }
    @Test void nullReturnsTrue() {
        DecimalMinValidator v = new DecimalMinValidator();
        v.initialize("0", true);
        assertTrue(v.isValid(null));
    }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/DecimalMaxValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DecimalMaxValidatorTest {
    @Test void inclusiveAboveReturnsFalse() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", true);
        assertFalse(v.isValid(100.6));
    }
    @Test void inclusiveAtReturnsTrue() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", true);
        assertTrue(v.isValid(100.5));
    }
    @Test void exclusiveAtReturnsFalse() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("100.5", false);
        assertFalse(v.isValid(100.5));
    }
    @Test void nullReturnsTrue() {
        DecimalMaxValidator v = new DecimalMaxValidator();
        v.initialize("0", true);
        assertTrue(v.isValid(null));
    }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/PositiveValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PositiveValidatorTest {
    private final PositiveValidator validator = new PositiveValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void positiveReturnsTrue() { assertTrue(validator.isValid(1)); }
    @Test void zeroReturnsFalse() { assertFalse(validator.isValid(0)); }
    @Test void negativeReturnsFalse() { assertFalse(validator.isValid(-1)); }
    @Test void positiveDoubleReturnsTrue() { assertTrue(validator.isValid(0.1)); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/PositiveOrZeroValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PositiveOrZeroValidatorTest {
    private final PositiveOrZeroValidator validator = new PositiveOrZeroValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void positiveReturnsTrue() { assertTrue(validator.isValid(1)); }
    @Test void zeroReturnsTrue() { assertTrue(validator.isValid(0)); }
    @Test void negativeReturnsFalse() { assertFalse(validator.isValid(-1)); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NegativeValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NegativeValidatorTest {
    private final NegativeValidator validator = new NegativeValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void negativeReturnsTrue() { assertTrue(validator.isValid(-1)); }
    @Test void zeroReturnsFalse() { assertFalse(validator.isValid(0)); }
    @Test void positiveReturnsFalse() { assertFalse(validator.isValid(1)); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NegativeOrZeroValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NegativeOrZeroValidatorTest {
    private final NegativeOrZeroValidator validator = new NegativeOrZeroValidator();

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void negativeReturnsTrue() { assertTrue(validator.isValid(-1)); }
    @Test void zeroReturnsTrue() { assertTrue(validator.isValid(0)); }
    @Test void positiveReturnsFalse() { assertFalse(validator.isValid(1)); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/DigitsValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DigitsValidatorTest {
    private DigitsValidator validator;

    @BeforeEach void setUp() { validator = new DigitsValidator(); validator.initialize(3, 2); }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void withinLimitsReturnsTrue() { assertTrue(validator.isValid(123.45)); }
    @Test void tooManyIntegerDigitsReturnsFalse() { assertFalse(validator.isValid(1234.5)); }
    @Test void tooManyFractionDigitsReturnsFalse() { assertFalse(validator.isValid(12.345)); }
    @Test void integerOnlyReturnsTrue() { assertTrue(validator.isValid(123)); }
    @Test void zeroReturnsTrue() { assertTrue(validator.isValid(0)); }
    @Test void stringInputReturnsTrue() { assertTrue(validator.isValid("12.34")); }
    @Test void nonNumberReturnsTrue() { assertTrue(validator.isValid(new Object())); }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn test -pl common -q`
Expected: FAIL — validator classes do not exist

- [ ] **Step 3: Implement all 9 validators**

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/MinValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class MinValidator {
    private long min;

    public void initialize(long min) { this.min = min; }

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) return ((Number) value).longValue() >= min;
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/MaxValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class MaxValidator {
    private long max;

    public void initialize(long max) { this.max = max; }

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) return ((Number) value).longValue() <= max;
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/DecimalMinValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class DecimalMinValidator {
    private double min;
    private boolean inclusive;

    public void initialize(String value, boolean inclusive) {
        this.min = Double.parseDouble(value);
        this.inclusive = inclusive;
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) {
            double d = ((Number) value).doubleValue();
            return inclusive ? d >= min : d > min;
        }
        if (value instanceof CharSequence) {
            double d = Double.parseDouble(value.toString());
            return inclusive ? d >= min : d > min;
        }
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/DecimalMaxValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class DecimalMaxValidator {
    private double max;
    private boolean inclusive;

    public void initialize(String value, boolean inclusive) {
        this.max = Double.parseDouble(value);
        this.inclusive = inclusive;
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) {
            double d = ((Number) value).doubleValue();
            return inclusive ? d <= max : d < max;
        }
        if (value instanceof CharSequence) {
            double d = Double.parseDouble(value.toString());
            return inclusive ? d <= max : d < max;
        }
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/PositiveValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class PositiveValidator {
    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) return ((Number) value).doubleValue() > 0;
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/PositiveOrZeroValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class PositiveOrZeroValidator {
    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) return ((Number) value).doubleValue() >= 0;
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NegativeValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class NegativeValidator {
    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) return ((Number) value).doubleValue() < 0;
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NegativeOrZeroValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class NegativeOrZeroValidator {
    public boolean isValid(Object value) {
        if (value == null) return true;
        if (value instanceof Number) return ((Number) value).doubleValue() <= 0;
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/DigitsValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

public class DigitsValidator {
    private int maxInteger;
    private int maxFraction;

    public void initialize(int integer, int fraction) {
        this.maxInteger = integer;
        this.maxFraction = fraction;
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        String s;
        if (value instanceof Number) {
            s = value.toString();
        } else if (value instanceof CharSequence) {
            s = value.toString();
        } else {
            return true;
        }
        if (s.startsWith("-")) s = s.substring(1);
        int dotIndex = s.indexOf('.');
        int integerPart = dotIndex == -1 ? s.length() : dotIndex;
        int fractionPart = dotIndex == -1 ? 0 : s.length() - dotIndex - 1;
        return integerPart <= maxInteger && fractionPart <= maxFraction;
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -pl common -q`
Expected: PASS — all tests green

- [ ] **Step 5: Commit**

```bash
git add common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/ common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/
git commit -m "feat: add numeric constraint validators (Min, Max, DecimalMin/Max, Positive, Negative, Digits)

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```

---

### Task 4: Collection Constraint Validators (2)

NotEmpty, Size — both handle String, Collection, Map, Object[]

**Files:**
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NotEmptyValidator.java`
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/SizeValidator.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NotEmptyValidatorTest.java`
- Test: `common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/SizeValidatorTest.java`

**Interfaces:**
- Consumes: nothing from earlier tasks
- Produces: `NotEmptyValidator.isValid(Object)`, `SizeValidator.initialize(int min, int max)` + `isValid(Object)`

- [ ] **Step 1: Write failing tests**

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/NotEmptyValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class NotEmptyValidatorTest {
    private final NotEmptyValidator validator = new NotEmptyValidator();

    @Test void nullReturnsFalse() { assertFalse(validator.isValid(null)); }
    @Test void emptyStringReturnsFalse() { assertFalse(validator.isValid("")); }
    @Test void nonEmptyStringReturnsTrue() { assertTrue(validator.isValid("a")); }
    @Test void emptyCollectionReturnsFalse() { assertFalse(validator.isValid(Collections.emptyList())); }
    @Test void nonEmptyCollectionReturnsTrue() { assertTrue(validator.isValid(List.of("a"))); }
    @Test void emptyMapReturnsFalse() { assertFalse(validator.isValid(Collections.emptyMap())); }
    @Test void nonEmptyMapReturnsTrue() { assertTrue(validator.isValid(Map.of("k", "v"))); }
    @Test void emptyArrayReturnsFalse() { assertFalse(validator.isValid(new Object[0])); }
    @Test void nonEmptyArrayReturnsTrue() { assertTrue(validator.isValid(new Object[]{"a"})); }
}
```

```java
// common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/SizeValidatorTest.java
package org.treblereel.gwt.jakarta.validation.constraints;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SizeValidatorTest {
    private SizeValidator validator;

    @BeforeEach void setUp() { validator = new SizeValidator(); validator.initialize(2, 5); }

    @Test void nullReturnsTrue() { assertTrue(validator.isValid(null)); }
    @Test void stringTooShortReturnsFalse() { assertFalse(validator.isValid("a")); }
    @Test void stringAtMinReturnsTrue() { assertTrue(validator.isValid("ab")); }
    @Test void stringAtMaxReturnsTrue() { assertTrue(validator.isValid("abcde")); }
    @Test void stringTooLongReturnsFalse() { assertFalse(validator.isValid("abcdef")); }
    @Test void collectionTooSmallReturnsFalse() { assertFalse(validator.isValid(List.of("a"))); }
    @Test void collectionAtMinReturnsTrue() { assertTrue(validator.isValid(List.of("a", "b"))); }
    @Test void mapTooSmallReturnsFalse() { assertFalse(validator.isValid(Map.of("k", "v"))); }
    @Test void arrayTooSmallReturnsFalse() { assertFalse(validator.isValid(new Object[]{"a"})); }
    @Test void arrayAtMinReturnsTrue() { assertTrue(validator.isValid(new Object[]{"a", "b"})); }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn test -pl common -q`
Expected: FAIL — validator classes do not exist

- [ ] **Step 3: Implement both validators**

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/NotEmptyValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

import java.util.Collection;
import java.util.Map;

public class NotEmptyValidator {
    public boolean isValid(Object value) {
        if (value == null) return false;
        if (value instanceof CharSequence) return ((CharSequence) value).length() > 0;
        if (value instanceof Collection) return !((Collection<?>) value).isEmpty();
        if (value instanceof Map) return !((Map<?, ?>) value).isEmpty();
        if (value instanceof Object[]) return ((Object[]) value).length > 0;
        return true;
    }
}
```

```java
// common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/SizeValidator.java
package org.treblereel.gwt.jakarta.validation.constraints;

import java.util.Collection;
import java.util.Map;

public class SizeValidator {
    private int min;
    private int max;

    public void initialize(int min, int max) {
        this.min = min;
        this.max = max;
    }

    public boolean isValid(Object value) {
        if (value == null) return true;
        int size;
        if (value instanceof CharSequence) size = ((CharSequence) value).length();
        else if (value instanceof Collection) size = ((Collection<?>) value).size();
        else if (value instanceof Map) size = ((Map<?, ?>) value).size();
        else if (value instanceof Object[]) size = ((Object[]) value).length;
        else return true;
        return size >= min && size <= max;
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -pl common -q`
Expected: PASS — all tests green

- [ ] **Step 5: Commit**

```bash
git add common/src/main/java/org/treblereel/gwt/jakarta/validation/constraints/ common/src/test/java/org/treblereel/gwt/jakarta/validation/constraints/
git commit -m "feat: add collection constraint validators (NotEmpty, Size)

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```

---

### Task 5: Processor Infrastructure

AptContext, BeanInfo, PropertyInfo, ConstraintInfo, ConstraintValidatorRegistry, ValidationProcessor

**Files:**
- Create: `processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/AptContext.java`
- Create: `processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/BeanInfo.java`
- Create: `processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/PropertyInfo.java`
- Create: `processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ConstraintInfo.java`
- Create: `processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ConstraintValidatorRegistry.java`
- Create: `processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ValidationProcessor.java`
- Test: `processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/ConstraintValidatorRegistryTest.java`
- Delete: `processor/src/main/java/org/treblereel/gwt/jakarta/validation/.gitkeep`
- Delete: `processor/src/test/java/org/treblereel/gwt/jakarta/validation/.gitkeep`
- Delete: `processor/src/main/resources/templates/.gitkeep`

**Interfaces:**
- Consumes: `@Validatable`, `@ValidatorFactory` annotations from Task 1 (via common dependency)
- Produces: `ValidationProcessor` (annotation processor entry point), `AptContext(ProcessingEnvironment)`, `BeanInfo(TypeElement, String, String, List<PropertyInfo>)`, `PropertyInfo(String, String, String, List<ConstraintInfo>)`, `ConstraintInfo(String, String, String, List<String>)`, `ConstraintValidatorRegistry.getMapping(String)`, `ConstraintValidatorRegistry.isConstraint(String)`

- [ ] **Step 1: Write failing test for ConstraintValidatorRegistry**

```java
// processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/ConstraintValidatorRegistryTest.java
package org.treblereel.gwt.jakarta.validation.processor;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConstraintValidatorRegistryTest {

    @Test
    void notNullIsMapped() {
        assertTrue(ConstraintValidatorRegistry.isConstraint("jakarta.validation.constraints.NotNull"));
        ConstraintValidatorRegistry.ConstraintMapping mapping =
                ConstraintValidatorRegistry.getMapping("jakarta.validation.constraints.NotNull");
        assertNotNull(mapping);
        assertEquals("NotNullValidator", mapping.validatorSimpleName);
        assertTrue(mapping.initParameterNames.isEmpty());
    }

    @Test
    void sizeIsMappedWithInitParams() {
        ConstraintValidatorRegistry.ConstraintMapping mapping =
                ConstraintValidatorRegistry.getMapping("jakarta.validation.constraints.Size");
        assertNotNull(mapping);
        assertEquals("SizeValidator", mapping.validatorSimpleName);
        assertEquals(2, mapping.initParameterNames.size());
        assertEquals("min", mapping.initParameterNames.get(0));
        assertEquals("max", mapping.initParameterNames.get(1));
    }

    @Test
    void minIsMappedWithValueParam() {
        ConstraintValidatorRegistry.ConstraintMapping mapping =
                ConstraintValidatorRegistry.getMapping("jakarta.validation.constraints.Min");
        assertNotNull(mapping);
        assertEquals("MinValidator", mapping.validatorSimpleName);
        assertEquals(1, mapping.initParameterNames.size());
        assertEquals("value", mapping.initParameterNames.get(0));
    }

    @Test
    void unknownAnnotationReturnsNull() {
        assertFalse(ConstraintValidatorRegistry.isConstraint("com.example.Custom"));
        assertNull(ConstraintValidatorRegistry.getMapping("com.example.Custom"));
    }

    @Test
    void all18ConstraintsRegistered() {
        String[] constraints = {
                "NotNull", "Null", "AssertTrue", "AssertFalse", "NotBlank", "NotEmpty",
                "Pattern", "Email", "Size", "Min", "Max", "DecimalMin", "DecimalMax",
                "Positive", "PositiveOrZero", "Negative", "NegativeOrZero", "Digits"
        };
        for (String name : constraints) {
            assertTrue(ConstraintValidatorRegistry.isConstraint(
                    "jakarta.validation.constraints." + name), "Missing: " + name);
        }
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -pl processor -q`
Expected: FAIL — classes do not exist

- [ ] **Step 3: Implement all processor infrastructure classes**

```java
// processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/AptContext.java
package org.treblereel.gwt.jakarta.validation.processor;

import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;

public class AptContext {

    private final ProcessingEnvironment processingEnv;
    private RoundEnvironment roundEnv;

    public AptContext(ProcessingEnvironment processingEnv) {
        this.processingEnv = processingEnv;
    }

    public void setRoundEnvironment(RoundEnvironment roundEnv) {
        this.roundEnv = roundEnv;
    }

    public ProcessingEnvironment getProcessingEnv() { return processingEnv; }

    public RoundEnvironment getRoundEnv() { return roundEnv; }
}
```

```java
// processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/BeanInfo.java
package org.treblereel.gwt.jakarta.validation.processor;

import javax.lang.model.element.TypeElement;
import java.util.List;

public class BeanInfo {

    private final TypeElement typeElement;
    private final String packageName;
    private final String simpleName;
    private final List<PropertyInfo> properties;

    public BeanInfo(TypeElement typeElement, String packageName,
                    String simpleName, List<PropertyInfo> properties) {
        this.typeElement = typeElement;
        this.packageName = packageName;
        this.simpleName = simpleName;
        this.properties = properties;
    }

    public TypeElement getTypeElement() { return typeElement; }
    public String getPackageName() { return packageName; }
    public String getSimpleName() { return simpleName; }
    public List<PropertyInfo> getProperties() { return properties; }
    public String getQualifiedName() {
        return packageName.isEmpty() ? simpleName : packageName + "." + simpleName;
    }
}
```

```java
// processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/PropertyInfo.java
package org.treblereel.gwt.jakarta.validation.processor;

import java.util.List;

public class PropertyInfo {

    private final String name;
    private final String getterName;
    private final String returnType;
    private final List<ConstraintInfo> constraints;

    public PropertyInfo(String name, String getterName,
                        String returnType, List<ConstraintInfo> constraints) {
        this.name = name;
        this.getterName = getterName;
        this.returnType = returnType;
        this.constraints = constraints;
    }

    public String getName() { return name; }
    public String getGetterName() { return getterName; }
    public String getReturnType() { return returnType; }
    public List<ConstraintInfo> getConstraints() { return constraints; }
}
```

```java
// processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ConstraintInfo.java
package org.treblereel.gwt.jakarta.validation.processor;

import java.util.List;

public class ConstraintInfo {

    private final String validatorClassName;
    private final String validatorPackage;
    private final String messageTemplate;
    private final List<String> initArgs;

    public ConstraintInfo(String validatorClassName, String validatorPackage,
                          String messageTemplate, List<String> initArgs) {
        this.validatorClassName = validatorClassName;
        this.validatorPackage = validatorPackage;
        this.messageTemplate = messageTemplate;
        this.initArgs = initArgs;
    }

    public String getValidatorClassName() { return validatorClassName; }
    public String getValidatorPackage() { return validatorPackage; }
    public String getMessageTemplate() { return messageTemplate; }
    public List<String> getInitArgs() { return initArgs; }
    public boolean getHasInitialize() { return !initArgs.isEmpty(); }
    public String getInitArgsString() { return String.join(", ", initArgs); }
}
```

```java
// processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ConstraintValidatorRegistry.java
package org.treblereel.gwt.jakarta.validation.processor;

import java.util.*;

public class ConstraintValidatorRegistry {

    public static class ConstraintMapping {
        public final String validatorSimpleName;
        public final String validatorPackage;
        public final List<String> initParameterNames;

        ConstraintMapping(String validatorSimpleName, String validatorPackage,
                          List<String> initParameterNames) {
            this.validatorSimpleName = validatorSimpleName;
            this.validatorPackage = validatorPackage;
            this.initParameterNames = initParameterNames;
        }
    }

    private static final String PKG = "org.treblereel.gwt.jakarta.validation.constraints";
    private static final Map<String, ConstraintMapping> MAPPINGS = new LinkedHashMap<>();

    static {
        register("jakarta.validation.constraints.NotNull", "NotNullValidator");
        register("jakarta.validation.constraints.Null", "NullValidator");
        register("jakarta.validation.constraints.AssertTrue", "AssertTrueValidator");
        register("jakarta.validation.constraints.AssertFalse", "AssertFalseValidator");
        register("jakarta.validation.constraints.NotBlank", "NotBlankValidator");
        register("jakarta.validation.constraints.NotEmpty", "NotEmptyValidator");
        register("jakarta.validation.constraints.Pattern", "PatternValidator", "regexp");
        register("jakarta.validation.constraints.Email", "EmailValidator");
        register("jakarta.validation.constraints.Size", "SizeValidator", "min", "max");
        register("jakarta.validation.constraints.Min", "MinValidator", "value");
        register("jakarta.validation.constraints.Max", "MaxValidator", "value");
        register("jakarta.validation.constraints.DecimalMin", "DecimalMinValidator", "value", "inclusive");
        register("jakarta.validation.constraints.DecimalMax", "DecimalMaxValidator", "value", "inclusive");
        register("jakarta.validation.constraints.Positive", "PositiveValidator");
        register("jakarta.validation.constraints.PositiveOrZero", "PositiveOrZeroValidator");
        register("jakarta.validation.constraints.Negative", "NegativeValidator");
        register("jakarta.validation.constraints.NegativeOrZero", "NegativeOrZeroValidator");
        register("jakarta.validation.constraints.Digits", "DigitsValidator", "integer", "fraction");
    }

    private static void register(String annotationFqn, String validatorSimpleName,
                                  String... initParams) {
        MAPPINGS.put(annotationFqn, new ConstraintMapping(validatorSimpleName, PKG,
                initParams.length > 0 ? Arrays.asList(initParams) : Collections.emptyList()));
    }

    public static ConstraintMapping getMapping(String annotationQualifiedName) {
        return MAPPINGS.get(annotationQualifiedName);
    }

    public static boolean isConstraint(String annotationQualifiedName) {
        return MAPPINGS.containsKey(annotationQualifiedName);
    }
}
```

```java
// processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ValidationProcessor.java
package org.treblereel.gwt.jakarta.validation.processor;

import com.google.auto.service.AutoService;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.tools.Diagnostic;
import java.util.*;

@AutoService(Processor.class)
@SupportedAnnotationTypes({
        "org.treblereel.gwt.jakarta.validation.Validatable",
        "org.treblereel.gwt.jakarta.validation.ValidatorFactory"
})
@SupportedSourceVersion(SourceVersion.RELEASE_21)
public class ValidationProcessor extends AbstractProcessor {

    private AptContext context;

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        this.context = new AptContext(processingEnv);
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        if (roundEnv.processingOver()) return false;

        context.setRoundEnvironment(roundEnv);

        Set<TypeElement> validatableBeans = new LinkedHashSet<>();

        for (Element element : roundEnv.getElementsAnnotatedWith(
                processingEnv.getElementUtils().getTypeElement(
                        "org.treblereel.gwt.jakarta.validation.Validatable"))) {
            if (element.getKind() != ElementKind.CLASS) {
                processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
                        "@Validatable can only be applied to classes", element);
                continue;
            }
            TypeElement typeElement = (TypeElement) element;
            validatableBeans.add(typeElement);
            new ValidatableGenerator(context).generate(typeElement);
        }

        for (Element element : roundEnv.getElementsAnnotatedWith(
                processingEnv.getElementUtils().getTypeElement(
                        "org.treblereel.gwt.jakarta.validation.ValidatorFactory"))) {
            if (element.getKind() != ElementKind.INTERFACE) {
                processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
                        "@ValidatorFactory can only be applied to interfaces", element);
                continue;
            }
            new ValidatorFactoryGenerator(context).generate((TypeElement) element, validatableBeans);
        }

        return false;
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -pl processor -q`
Expected: PASS — registry tests pass. `ValidationProcessor` compiles (references `ValidatableGenerator` and `ValidatorFactoryGenerator` which don't exist yet — they are created in Tasks 6 and 7). If compilation fails, create empty stub classes:

```java
// Stub — processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ValidatableGenerator.java
package org.treblereel.gwt.jakarta.validation.processor;
import javax.lang.model.element.TypeElement;
public class ValidatableGenerator {
    public ValidatableGenerator(AptContext context) {}
    public void generate(TypeElement element) {}
}
```

```java
// Stub — processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ValidatorFactoryGenerator.java
package org.treblereel.gwt.jakarta.validation.processor;
import javax.lang.model.element.TypeElement;
import java.util.Set;
public class ValidatorFactoryGenerator {
    public ValidatorFactoryGenerator(AptContext context) {}
    public void generate(TypeElement element, Set<TypeElement> beans) {}
}
```

- [ ] **Step 5: Delete .gitkeep files and commit**

```bash
rm -f processor/src/main/java/org/treblereel/gwt/jakarta/validation/.gitkeep
rm -f processor/src/test/java/org/treblereel/gwt/jakarta/validation/.gitkeep
rm -f processor/src/main/resources/templates/.gitkeep
git add processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/
git commit -m "feat: add processor infrastructure (AptContext, metadata classes, registry, processor entry point)

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```

---

### Task 6: ValidatableGenerator + Freemarker Template + Integration Tests

**Files:**
- Modify: `processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ValidatableGenerator.java` (replace stub)
- Create: `processor/src/main/resources/templates/validator.ftl`
- Create: `processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/beans/SimpleBean.java`
- Create: `processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/beans/FullBean.java`
- Test: `processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/SimpleBeanValidatorTest.java`
- Test: `processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/FullBeanValidatorTest.java`

**Interfaces:**
- Consumes: `AptContext`, `BeanInfo`, `PropertyInfo`, `ConstraintInfo`, `ConstraintValidatorRegistry` from Task 5; all constraint validators from Tasks 2-4; `ConstraintViolationImpl.of()` from Task 1
- Produces: `ValidatableGenerator(AptContext).generate(TypeElement)` — generates `{BeanName}Validator` classes with `INSTANCE` field and `validate(Bean)` method

- [ ] **Step 1: Create test beans**

```java
// processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/beans/SimpleBean.java
package org.treblereel.gwt.jakarta.validation.processor.beans;

import jakarta.validation.constraints.NotNull;
import org.treblereel.gwt.jakarta.validation.Validatable;

@Validatable
public class SimpleBean {
    @NotNull
    private String name;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
```

```java
// processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/beans/FullBean.java
package org.treblereel.gwt.jakarta.validation.processor.beans;

import jakarta.validation.constraints.*;
import org.treblereel.gwt.jakarta.validation.Validatable;

@Validatable
public class FullBean {
    @NotNull
    private String title;

    @Size(min = 1, max = 100)
    private String author;

    @Min(0)
    @Max(5000)
    private int pageCount;

    @Email
    private String contactEmail;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public int getPageCount() { return pageCount; }
    public void setPageCount(int pageCount) { this.pageCount = pageCount; }
    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
}
```

- [ ] **Step 2: Write failing integration tests**

```java
// processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/SimpleBeanValidatorTest.java
package org.treblereel.gwt.jakarta.validation.processor;

import jakarta.validation.ConstraintViolation;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.SimpleBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.SimpleBeanValidator;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SimpleBeanValidatorTest {

    @Test
    void validBeanProducesNoViolations() {
        SimpleBean bean = new SimpleBean();
        bean.setName("test");
        Set<ConstraintViolation<SimpleBean>> violations =
                SimpleBeanValidator.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    void nullNameProducesViolation() {
        SimpleBean bean = new SimpleBean();
        Set<ConstraintViolation<SimpleBean>> violations =
                SimpleBeanValidator.INSTANCE.validate(bean);
        assertEquals(1, violations.size());
        ConstraintViolation<SimpleBean> violation = violations.iterator().next();
        assertEquals("name", violation.getPropertyPath().toString());
        assertEquals("{jakarta.validation.constraints.NotNull.message}",
                violation.getMessageTemplate());
        assertNull(violation.getInvalidValue());
        assertSame(bean, violation.getRootBean());
    }
}
```

```java
// processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/FullBeanValidatorTest.java
package org.treblereel.gwt.jakarta.validation.processor;

import jakarta.validation.ConstraintViolation;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.FullBean;
import org.treblereel.gwt.jakarta.validation.processor.beans.FullBeanValidator;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class FullBeanValidatorTest {

    @Test
    void validBeanProducesNoViolations() {
        FullBean bean = new FullBean();
        bean.setTitle("My Book");
        bean.setAuthor("Author");
        bean.setPageCount(200);
        bean.setContactEmail("a@b.com");
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    void nullTitleProducesViolation() {
        FullBean bean = new FullBean();
        bean.setAuthor("Author");
        bean.setPageCount(200);
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertTrue(paths.contains("title"));
    }

    @Test
    void authorTooLongProducesViolation() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("A".repeat(101));
        bean.setPageCount(200);
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertTrue(paths.contains("author"));
    }

    @Test
    void negativePageCountProducesViolation() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(-1);
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertTrue(paths.contains("pageCount"));
    }

    @Test
    void invalidEmailProducesViolation() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(200);
        bean.setContactEmail("not-an-email");
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        Set<String> paths = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertTrue(paths.contains("contactEmail"));
    }

    @Test
    void multipleConstraintsOnOnePropertyAllFire() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(6000);
        Set<ConstraintViolation<FullBean>> violations =
                FullBeanValidator.INSTANCE.validate(bean);
        long pageCountViolations = violations.stream()
                .filter(v -> "pageCount".equals(v.getPropertyPath().toString()))
                .count();
        assertEquals(1, pageCountViolations);
    }
}
```

- [ ] **Step 3: Implement ValidatableGenerator (replace stub)**

```java
// processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ValidatableGenerator.java
package org.treblereel.gwt.jakarta.validation.processor;

import freemarker.template.Configuration;
import freemarker.template.Template;

import javax.annotation.processing.Filer;
import javax.lang.model.element.*;
import javax.lang.model.type.TypeMirror;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import java.io.Writer;
import java.util.*;

public class ValidatableGenerator {

    private final AptContext context;
    private final Configuration freemarkerConfig;

    public ValidatableGenerator(AptContext context) {
        this.context = context;
        this.freemarkerConfig = new Configuration(Configuration.VERSION_2_3_30);
        this.freemarkerConfig.setClassLoaderForTemplateLoading(
                getClass().getClassLoader(), "templates");
    }

    public void generate(TypeElement beanElement) {
        BeanInfo beanInfo = buildBeanInfo(beanElement);
        if (beanInfo.getProperties().isEmpty()) return;

        try {
            Map<String, Object> model = new HashMap<>();
            model.put("packageName", beanInfo.getPackageName());
            model.put("beanName", beanInfo.getSimpleName());
            model.put("properties", beanInfo.getProperties());

            String validatorName = beanInfo.getSimpleName() + "Validator";
            String qualifiedName = beanInfo.getPackageName().isEmpty()
                    ? validatorName
                    : beanInfo.getPackageName() + "." + validatorName;

            Filer filer = context.getProcessingEnv().getFiler();
            JavaFileObject sourceFile = filer.createSourceFile(qualifiedName, beanElement);
            Template template = freemarkerConfig.getTemplate("validator.ftl");

            try (Writer writer = sourceFile.openWriter()) {
                template.process(model, writer);
            }
        } catch (Exception e) {
            context.getProcessingEnv().getMessager().printMessage(
                    Diagnostic.Kind.ERROR,
                    "Failed to generate validator: " + e.getMessage(), beanElement);
        }
    }

    BeanInfo buildBeanInfo(TypeElement element) {
        String packageName = context.getProcessingEnv().getElementUtils()
                .getPackageOf(element).getQualifiedName().toString();
        String simpleName = element.getSimpleName().toString();

        List<PropertyInfo> properties = new ArrayList<>();

        for (Element enclosed : element.getEnclosedElements()) {
            if (enclosed.getKind() != ElementKind.FIELD) continue;
            VariableElement field = (VariableElement) enclosed;

            List<ConstraintInfo> constraints = extractConstraints(field);
            if (constraints.isEmpty()) continue;

            String fieldName = field.getSimpleName().toString();
            String getterName = findGetter(element, fieldName, field.asType());

            if (getterName == null) {
                context.getProcessingEnv().getMessager().printMessage(
                        Diagnostic.Kind.ERROR,
                        "No getter found for constrained field '" + fieldName + "'", field);
                continue;
            }

            properties.add(new PropertyInfo(fieldName, getterName,
                    field.asType().toString(), constraints));
        }

        return new BeanInfo(element, packageName, simpleName, properties);
    }

    private String findGetter(TypeElement type, String fieldName, TypeMirror fieldType) {
        String capitalized = Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
        String getName = "get" + capitalized;
        String isName = "is" + capitalized;

        for (Element enclosed : type.getEnclosedElements()) {
            if (enclosed.getKind() != ElementKind.METHOD) continue;
            ExecutableElement method = (ExecutableElement) enclosed;
            if (!method.getParameters().isEmpty()) continue;
            if (method.getModifiers().contains(Modifier.STATIC)) continue;

            String methodName = method.getSimpleName().toString();
            if (methodName.equals(getName) || methodName.equals(isName)) {
                return methodName;
            }
        }
        return null;
    }

    private List<ConstraintInfo> extractConstraints(Element element) {
        List<ConstraintInfo> constraints = new ArrayList<>();

        for (AnnotationMirror annotation : element.getAnnotationMirrors()) {
            String annotationName = annotation.getAnnotationType().toString();
            ConstraintValidatorRegistry.ConstraintMapping mapping =
                    ConstraintValidatorRegistry.getMapping(annotationName);

            if (mapping == null) continue;

            String messageTemplate = getAnnotationValue(annotation, "message",
                    "{" + annotationName + ".message}");

            List<String> initArgs = new ArrayList<>();
            for (String paramName : mapping.initParameterNames) {
                AnnotationValue value = getAnnotationElementValue(annotation, paramName);
                if (value != null) {
                    initArgs.add(formatAsJavaLiteral(value));
                }
            }

            constraints.add(new ConstraintInfo(
                    mapping.validatorSimpleName, mapping.validatorPackage,
                    messageTemplate, initArgs));
        }

        return constraints;
    }

    private String getAnnotationValue(AnnotationMirror annotation, String key,
                                       String defaultValue) {
        AnnotationValue value = getAnnotationElementValue(annotation, key);
        if (value == null) return defaultValue;
        Object v = value.getValue();
        return v instanceof String ? (String) v : defaultValue;
    }

    private AnnotationValue getAnnotationElementValue(AnnotationMirror annotation, String key) {
        for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry :
                context.getProcessingEnv().getElementUtils()
                        .getElementValuesWithDefaults(annotation).entrySet()) {
            if (entry.getKey().getSimpleName().toString().equals(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String formatAsJavaLiteral(AnnotationValue value) {
        Object v = value.getValue();
        if (v instanceof String) {
            return "\"" + escapeJavaString((String) v) + "\"";
        } else if (v instanceof Boolean) {
            return v.toString();
        } else if (v instanceof Long) {
            return v + "L";
        } else if (v instanceof Integer) {
            return v.toString();
        } else if (v instanceof Double) {
            return v + "D";
        } else if (v instanceof Float) {
            return v + "F";
        }
        return v.toString();
    }

    private String escapeJavaString(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
```

- [ ] **Step 4: Create Freemarker template**

```freemarker
<#-- processor/src/main/resources/templates/validator.ftl -->
package ${packageName};

import java.util.HashSet;
import java.util.Set;
import jakarta.validation.ConstraintViolation;
import org.treblereel.gwt.jakarta.validation.ConstraintViolationImpl;

public class ${beanName}Validator {

    public static final ${beanName}Validator INSTANCE = new ${beanName}Validator();

    public Set<ConstraintViolation<${beanName}>> validate(${beanName} bean) {
        Set<ConstraintViolation<${beanName}>> violations = new HashSet<>();
<#list properties as property>
        validate_${property.name}(bean, violations);
</#list>
        return violations;
    }
<#list properties as property>

    private void validate_${property.name}(${beanName} bean, Set<ConstraintViolation<${beanName}>> violations) {
<#list property.constraints as constraint>
        {
            ${constraint.validatorPackage}.${constraint.validatorClassName} validator = new ${constraint.validatorPackage}.${constraint.validatorClassName}();
<#if constraint.hasInitialize>
            validator.initialize(${constraint.initArgsString});
</#if>
            if (!validator.isValid(bean.${property.getterName}())) {
                violations.add(ConstraintViolationImpl.of(
                        "${constraint.messageTemplate}",
                        "${property.name}",
                        bean.${property.getterName}(),
                        bean));
            }
        }
</#list>
    }
</#list>
}
```

- [ ] **Step 5: Run tests to verify they pass**

Run: `mvn clean test -pl common,processor -q`
Expected: PASS — the processor runs during test-compile, generates `SimpleBeanValidator` and `FullBeanValidator`, integration tests verify validation behavior

- [ ] **Step 6: Commit**

```bash
git add processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ValidatableGenerator.java processor/src/main/resources/templates/validator.ftl processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/
git commit -m "feat: add ValidatableGenerator with Freemarker template and integration tests

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```

---

### Task 7: ValidatorFactoryGenerator + Template + Integration Tests

**Files:**
- Modify: `processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ValidatorFactoryGenerator.java` (replace stub)
- Create: `processor/src/main/resources/templates/factory.ftl`
- Create: `processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/beans/TestValidatorFactory.java`
- Test: `processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/ValidatorFactoryTest.java`

**Interfaces:**
- Consumes: `AptContext` from Task 5, generated `SimpleBeanValidator` and `FullBeanValidator` from Task 6, `@ValidatorFactory` annotation from Task 1
- Produces: `ValidatorFactoryGenerator(AptContext).generate(TypeElement, Set<TypeElement>)` — generates `{InterfaceName}Impl` with `INSTANCE` field and `validate(T bean)` method

- [ ] **Step 1: Create test factory interface**

```java
// processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/beans/TestValidatorFactory.java
package org.treblereel.gwt.jakarta.validation.processor.beans;

import org.treblereel.gwt.jakarta.validation.ValidatorFactory;

@ValidatorFactory
public interface TestValidatorFactory {
}
```

- [ ] **Step 2: Write failing integration test**

```java
// processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/ValidatorFactoryTest.java
package org.treblereel.gwt.jakarta.validation.processor;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.jakarta.validation.processor.beans.*;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ValidatorFactoryTest {

    @Test
    void validateSimpleBeanViaFactory() {
        SimpleBean bean = new SimpleBean();
        bean.setName("test");
        Set<ConstraintViolation<SimpleBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    void validateInvalidSimpleBeanViaFactory() {
        SimpleBean bean = new SimpleBean();
        Set<ConstraintViolation<SimpleBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertEquals(1, violations.size());
    }

    @Test
    void validateFullBeanViaFactory() {
        FullBean bean = new FullBean();
        bean.setTitle("Title");
        bean.setAuthor("Author");
        bean.setPageCount(200);
        Set<ConstraintViolation<FullBean>> violations =
                TestValidatorFactoryImpl.INSTANCE.validate(bean);
        assertTrue(violations.isEmpty());
    }

    @Test
    void unknownBeanTypeThrows() {
        assertThrows(ValidationException.class, () ->
                TestValidatorFactoryImpl.INSTANCE.validate("not a bean"));
    }
}
```

- [ ] **Step 3: Implement ValidatorFactoryGenerator (replace stub)**

```java
// processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ValidatorFactoryGenerator.java
package org.treblereel.gwt.jakarta.validation.processor;

import freemarker.template.Configuration;
import freemarker.template.Template;

import javax.annotation.processing.Filer;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import java.io.Writer;
import java.util.*;

public class ValidatorFactoryGenerator {

    private final AptContext context;
    private final Configuration freemarkerConfig;

    public ValidatorFactoryGenerator(AptContext context) {
        this.context = context;
        this.freemarkerConfig = new Configuration(Configuration.VERSION_2_3_30);
        this.freemarkerConfig.setClassLoaderForTemplateLoading(
                getClass().getClassLoader(), "templates");
    }

    public void generate(TypeElement factoryElement, Set<TypeElement> validatableBeans) {
        String packageName = context.getProcessingEnv().getElementUtils()
                .getPackageOf(factoryElement).getQualifiedName().toString();
        String factoryName = factoryElement.getSimpleName().toString();
        String qualifiedName = packageName.isEmpty()
                ? factoryName + "Impl"
                : packageName + "." + factoryName + "Impl";

        try {
            List<Map<String, String>> beans = new ArrayList<>();
            for (TypeElement bean : validatableBeans) {
                Map<String, String> beanModel = new HashMap<>();
                beanModel.put("qualifiedName", bean.getQualifiedName().toString());
                beanModel.put("validatorQualifiedName",
                        bean.getQualifiedName().toString() + "Validator");
                beans.add(beanModel);
            }

            Map<String, Object> model = new HashMap<>();
            model.put("packageName", packageName);
            model.put("factoryName", factoryName);
            model.put("beans", beans);

            Filer filer = context.getProcessingEnv().getFiler();
            JavaFileObject sourceFile = filer.createSourceFile(qualifiedName, factoryElement);
            Template template = freemarkerConfig.getTemplate("factory.ftl");

            try (Writer writer = sourceFile.openWriter()) {
                template.process(model, writer);
            }
        } catch (Exception e) {
            context.getProcessingEnv().getMessager().printMessage(
                    Diagnostic.Kind.ERROR,
                    "Failed to generate validator factory: " + e.getMessage(), factoryElement);
        }
    }
}
```

- [ ] **Step 4: Create Freemarker template**

```freemarker
<#-- processor/src/main/resources/templates/factory.ftl -->
package ${packageName};

import java.util.Set;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ValidationException;

public class ${factoryName}Impl implements ${factoryName} {

    public static final ${factoryName}Impl INSTANCE = new ${factoryName}Impl();

    @SuppressWarnings("unchecked")
    public <T> Set<ConstraintViolation<T>> validate(T bean) {
<#list beans as b>
        if (bean instanceof ${b.qualifiedName}) {
            return (Set) ${b.validatorQualifiedName}.INSTANCE.validate((${b.qualifiedName}) bean);
        }
</#list>
        throw new ValidationException("No validator registered for: " + bean.getClass().getName());
    }
}
```

- [ ] **Step 5: Run all tests to verify everything passes**

Run: `mvn clean test -q`
Expected: PASS — all common unit tests + all processor integration tests pass

- [ ] **Step 6: Commit**

```bash
git add processor/src/main/java/org/treblereel/gwt/jakarta/validation/processor/ValidatorFactoryGenerator.java processor/src/main/resources/templates/factory.ftl processor/src/test/java/org/treblereel/gwt/jakarta/validation/processor/
git commit -m "feat: add ValidatorFactoryGenerator with template and integration tests

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```
