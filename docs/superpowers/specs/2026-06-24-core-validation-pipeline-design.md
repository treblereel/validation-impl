# Core Validation Pipeline — Design Spec

**Date:** 2026-06-24
**Status:** Approved
**Scope:** Sub-project 1 of 4 — core pipeline with all 18 constraint validators

## Overview

Compile-time annotation processor that generates validators for J2CL/GWT-compatible beans. Users annotate bean classes with `@Validatable` and an interface with `@ValidatorFactory`. The processor generates per-bean validator classes and a factory implementation. All 18 standard Jakarta Validation constraint annotations are supported. No reflection at runtime.

## Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Trigger annotation | `@Validatable` on bean class | Automatic discovery, no explicit listing |
| Factory creation | `@ValidatorFactory` on user interface | User controls package/name, follows gwt3-processors pattern |
| Validator access | `BookValidator.INSTANCE.validate(book)` + factory | Direct static access per bean + factory for polymorphic use |
| Property access | Getters only (JavaBean convention) | Safest for J2CL/GWT, standard convention |
| Constraint scope | All 18 standard constraints | Complete from day one |
| Code generation | Freemarker templates | Follows gwt3-processors pattern |
| Processor architecture | Multi-generator with shared context | Separation of concerns, extensible |

## Out of Scope (Future Sub-Projects)

- **Sub-project 2:** Additional type-specific constraint validators (per-type variants)
- **Sub-project 3:** `@Valid` cascading + validation groups + `@GroupSequence`
- **Sub-project 4:** Message interpolation (resolving message templates to human-readable text)

## Annotations (`common` module)

Package: `org.treblereel.gwt.jakarta.validation`

### `@Validatable`

Marker annotation on bean classes. Triggers per-bean validator generation.

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Validatable {}
```

### `@ValidatorFactory`

Marker annotation on a user-defined interface. Triggers factory implementation generation. The interface itself is a marker — it can be empty. The generated implementation class adds the `validate(T bean)` method.

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidatorFactory {}
```

### Usage Example

```java
@Validatable
public class Book {
    @NotNull private String title;
    @Size(min = 1, max = 100) private String author;

    public String getTitle() { return title; }
    public String getAuthor() { return author; }
}

@ValidatorFactory
public interface MyValidatorFactory {}

// Usage:
Set<ConstraintViolation<Book>> violations = BookValidator.INSTANCE.validate(book);
// Or via factory:
MyValidatorFactoryImpl.INSTANCE.validate(book);
```

## Constraint Validators (`common` module)

Package: `org.treblereel.gwt.jakarta.validation.constraints`

18 runtime constraint validator classes implementing `jakarta.validation.ConstraintValidator<A, T>`.

### Type Coverage

| Constraint | Supported Types |
|-----------|----------------|
| `@NotNull` | `Object` |
| `@Null` | `Object` |
| `@AssertTrue` | `Boolean` |
| `@AssertFalse` | `Boolean` |
| `@NotEmpty` | `String`, `Collection`, `Map`, array |
| `@NotBlank` | `String` |
| `@Size` | `String`, `Collection`, `Map`, array |
| `@Min` | `Number` (int, long, double, float, short, byte + wrappers) |
| `@Max` | `Number` (same) |
| `@DecimalMin` | `Number`, `String` |
| `@DecimalMax` | `Number`, `String` |
| `@Positive` | `Number` |
| `@PositiveOrZero` | `Number` |
| `@Negative` | `Number` |
| `@NegativeOrZero` | `Number` |
| `@Digits` | `Number`, `String` |
| `@Pattern` | `String` |
| `@Email` | `String` |

### Behavior Rules

- All validators return `true` for `null` input (per Jakarta Validation spec — nullness is `@NotNull`'s job)
- Exception: `@NotNull`, `@NotEmpty`, `@NotBlank` which explicitly check for null/empty
- Validators that need constraint parameters (e.g., `@Size`, `@Min`) expose a custom `initialize(...)` method with primitive/String parameters (not the annotation itself, since annotation instances aren't available at runtime in J2CL). The generated code calls this method with values extracted at compile time from the annotation mirror.
- Validators without parameters (e.g., `@NotNull`, `@AssertTrue`) need no initialization.
- No J2CL-incompatible APIs: numeric validators use `double`/`long` comparison, no `BigDecimal`/`BigInteger`

## Annotation Processor (`processor` module)

### Entry Point

`ValidationProcessor extends AbstractProcessor`
- `@AutoService(Processor.class)`
- `@SupportedAnnotationTypes({"org.treblereel.gwt.jakarta.validation.Validatable", "org.treblereel.gwt.jakarta.validation.ValidatorFactory"})`
- Creates `AptContext` holding `ProcessingEnvironment` + `RoundEnvironment`
- Dispatches to generators based on annotation type

### Generators

**`ValidatableGenerator`** — for each `@Validatable` bean:
1. Discovers all getter methods with constraint annotations
2. Builds `BeanInfo` metadata (property name, return type, constraint descriptors)
3. Passes metadata to Freemarker template `validator.ftlh` → generates `{BeanName}Validator`

**`ValidatorFactoryGenerator`** — for the `@ValidatorFactory` interface:
1. Collects all `@Validatable` beans discovered in this round
2. Generates `{InterfaceName}Impl` via Freemarker template `factory.ftlh`
3. Generated factory has `validate(Object bean)` dispatching to correct per-bean validator

### Metadata Classes

- `AptContext` — holds processing environment, round environment, generator registry
- `BeanInfo` — describes one `@Validatable` bean: type element, list of `PropertyInfo`
- `PropertyInfo` — one constrained property: name, getter method, return type, list of `ConstraintInfo`
- `ConstraintInfo` — one constraint annotation on a property: annotation mirror, validator class to use, annotation parameters

## Generated Code

### Per-Bean Validator (`validator.ftlh`)

Generated in the same package as the bean. Name: `{BeanName}Validator`.

```java
public class BookValidator {
    public static final BookValidator INSTANCE = new BookValidator();

    public Set<ConstraintViolation<Book>> validate(Book bean) {
        Set<ConstraintViolation<Book>> violations = new HashSet<>();
        validateTitle(bean, violations);
        validateAuthor(bean, violations);
        return violations;
    }

    private void validateTitle(Book bean, Set<ConstraintViolation<Book>> violations) {
        NotNullValidator notNullValidator = new NotNullValidator();
        if (!notNullValidator.isValid(bean.getTitle(), null)) {
            violations.add(ConstraintViolationImpl.of(
                "{jakarta.validation.constraints.NotNull.message}",
                "title", bean.getTitle(), bean));
        }
    }

    private void validateAuthor(Book bean, Set<ConstraintViolation<Book>> violations) {
        SizeValidator sizeValidator = new SizeValidator();
        // Initialize with annotation parameters
        sizeValidator.initialize(1, 100);
        if (!sizeValidator.isValid(bean.getAuthor(), null)) {
            violations.add(ConstraintViolationImpl.of(
                "{jakarta.validation.constraints.Size.message}",
                "author", bean.getAuthor(), bean));
        }
    }
}
```

### Factory Implementation (`factory.ftlh`)

Generated in the same package as the annotated interface. Name: `{InterfaceName}Impl`.

```java
public class MyValidatorFactoryImpl implements MyValidatorFactory {
    public static final MyValidatorFactoryImpl INSTANCE = new MyValidatorFactoryImpl();

    public <T> Set<ConstraintViolation<T>> validate(T bean) {
        if (bean instanceof Book) {
            return (Set) BookValidator.INSTANCE.validate((Book) bean);
        }
        throw new ValidationException("No validator for: " + bean.getClass().getName());
    }
}
```

### Runtime Support (`common` module)

**`ConstraintViolationImpl<T>`** — implements `jakarta.validation.ConstraintViolation<T>`:
- Holds: message template, property path (as string), invalid value, root bean
- Immutable value object
- Factory method: `ConstraintViolationImpl.of(messageTemplate, propertyPath, invalidValue, rootBean)`
- Package: `org.treblereel.gwt.jakarta.validation`

**`PropertyPathImpl`** — implements `jakarta.validation.Path`:
- Simple string-based path (e.g., `"title"`, `"author"`)
- Package: `org.treblereel.gwt.jakarta.validation`

## Templates

Location: `processor/src/main/resources/templates/`

- `validator.ftlh` — per-bean validator class
- `factory.ftlh` — factory implementation class

## Testing Strategy

### Unit Tests (`common` module)

One test class per constraint validator (18 test classes):
- Test `isValid()` with valid values, invalid values, null input, boundary cases
- Test `ConstraintViolationImpl` — construction, getters, property path

Example test patterns:
- `NotNullValidatorTest` — null returns false, non-null returns true
- `SizeValidatorTest` — string too short, too long, exact min, exact max, null returns true
- `MinValidatorTest` — below min returns false, at min returns true, above returns true, null returns true

### Integration Tests (`processor` module)

Annotation processor runs during `test-compile` (same as gwt3-processors pattern).

Test beans in test sources:
- `SimpleBean` — one `@NotNull` property (minimal end-to-end)
- `FullBean` — multiple properties with different constraints
- `NumericBean` — `@Min`, `@Max`, `@Positive`, `@Negative`, `@Digits`, `@DecimalMin`, `@DecimalMax`
- `StringBean` — `@NotBlank`, `@NotEmpty`, `@Size`, `@Pattern`, `@Email`
- `CollectionBean` — `@NotEmpty`, `@Size` on `Collection`, `Map`

Test scenarios:
- Valid bean → empty violation set
- Invalid bean → correct violations with right property paths and message templates
- Multiple constraints on one property all fire
- Multiple constrained properties on one bean
- Factory delegates to correct per-bean validator
- Error cases: `@Validatable` on non-class, missing getter for constrained field
