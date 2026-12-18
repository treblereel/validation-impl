# validation-impl

Jakarta Validation for J2CL and GWT 2. At compile time an annotation processor generates a
validator for every class that has a field with a Jakarta Validation annotation, so nothing is
looked up by reflection at runtime. Beans need no marker annotation.

## Modules

| Artifact | Purpose |
|----------|---------|
| `validation-common` | Runtime types and constraint validators. J2CL/GWT compatible, ships its sources and `Validation.gwt.xml`. |
| `validation-processor` | Annotation processor (JVM only, compile time). |

Requires Java 21 or newer to compile; the generated code itself uses only Java 8 constructs.

## Setup

```xml
<dependency>
    <groupId>org.treblereel.gwt.jakarta.validation</groupId>
    <artifactId>validation-common</artifactId>
    <version>0.4</version>
</dependency>
```

Add the processor to the compiler's processor path (JDK 23+ no longer discovers processors on
the classpath):

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <configuration>
        <annotationProcessorPaths>
            <path>
                <groupId>org.treblereel.gwt.jakarta.validation</groupId>
                <artifactId>validation-processor</artifactId>
                <version>0.4</version>
            </path>
        </annotationProcessorPaths>
    </configuration>
</plugin>
```

For GWT 2, inherit the module:

```xml
<inherits name="org.treblereel.gwt.jakarta.validation.Validation"/>
```

## Usage

```java
public class Person {
    @NotBlank
    private String name;

    @Valid
    private List<Address> addresses = new ArrayList<>();

    public String getName() { return name; }
    public List<Address> getAddresses() { return addresses; }
}

Set<ConstraintViolation<Person>> violations = PersonValidator.INSTANCE.validate(person);
// e.g. "addresses[0].street": must not be blank
```

A validator is generated for:

- every class or record that declares a field with a constraint (built-in or custom) or `@Valid`,
  nested classes included;
- every class reached through a `@Valid` field.

It is named `<Bean>Validator`, or `<Outer>_<Inner>Validator` for a nested class, and lives in the
bean's package. Constrained fields must have a getter the validator can call (public, or
package-private in the same package); records use their accessors. Private, local and anonymous
classes cannot be referenced from a generated validator: their constraints are skipped with a
compiler warning. Classes that only have constraints on method parameters (services, for example)
are not treated as beans, see [Method validation](#method-validation). If a library already ships `<Bean>Validator`, it is reused.

## What is supported

- All built-in constraints of `jakarta4g-validation-api`, with exact numeric comparison
  (`long` beyond 2^53, `BigDecimal`, `BigInteger`; NaN is invalid).
- Custom constraints with a `@Constraint(validatedBy = ...)` validator. Annotation attributes are
  passed to an `initialize` method whose parameter names match them, for example
  `initialize(int max)`. `isValid(value, ConstraintValidatorContext)` may disable the default
  violation and add violations with their own message templates.
- Message templates, see [Messages](#messages).
- Groups, including group interfaces that extend a declared group.
- Constraints inherited from superclasses.
- `@Valid` on beans, `List`/`Set`/`Iterable`, `Map` values, arrays and `Optional`, with property
  paths such as `items[0].name` and `map[key].name`. Cycles in the object graph are detected.

## Method validation

Constraints and `@Valid` on the parameters and return value of a method are checked by the code
that calls it, not by a bean validator: a framework that generates the calls of its beans' methods
(such as the crysknife DI container) uses `ExecutableValidation` from `validation-processor`
while it generates them:

```java
ExecutableValidation validation = new ExecutableValidation(processingEnv);
if (validation.isValidated(bean, method)) {
    validation.validatorFor(bean, method).ifPresent(calls -> {
        String before = calls.parametersCall("this", List.of("p0", "p1")); // null: nothing to check
        String after = calls.returnValueCall("this", "result");
        // emit before ... call the method ... after
    });
}
validation.writeValidators(); // once per round
```

It writes `<Bean>ExecutableValidator` next to the bean, with a static method per validated
method that throws a `ConstraintViolationException` with paths such as `save.order.name`,
`save.comment` and `save.<return value>`. A `@Valid` parameter is validated by the bean's own
validator: its class must be compiled with `validation-processor`, in the same compilation or in
its library. Only the `Default` group is validated.

Constraints declared on an overridden method or an implemented interface method apply to the
override. As the specification requires, an override must not add parameter constraints, and
`@Valid` on the return value is declared at most once in a hierarchy; both are build errors.
Getters (`getX()`, `isX()`) keep their property meaning and are not method-validated; static
methods, constructor parameters and `@ValidateOnExecution` are not supported.

## Messages

Messages are English and are filled in at runtime. In a message, `{name}` becomes:

- the constraint attribute of that name, e.g. `{max}`;
- the validated value, for `{validatedValue}`;
- the text of a message key, e.g. `{jakarta.validation.constraints.NotNull.message}`. A key's
  text may use attributes and `{validatedValue}`, but not other keys.

Anything else is left as written. Templates added through
`ConstraintValidatorContext.buildConstraintViolationWithTemplate` work the same way.

A `ValidationMessages.properties` at the root of the compile classpath (for Maven,
`src/main/resources`) adds keys and may override the built-in texts:

```properties
order.qty.min=quantity must be at least {value}
jakarta.validation.constraints.NotNull.message=is required
```

The processor turns it into the generated class
`org.treblereel.gwt.jakarta.validation.ApplicationMessages`, so keep the file in the application
only, not in libraries. A misspelled key is not reported at build time: it shows up in the message
as `{misspelled.key}`.

## Not supported yet

Unsupported usages fail the build with an error rather than being silently ignored.

- Constraints on getters (annotate the field), static methods and constructor parameters;
  container-element constraints such as `List<@NotNull String>`. Constraints on the parameters
  and return value of other methods are validated only through
  [method validation](#method-validation); cross-parameter constraints are not supported.
- `@GroupSequence` and `@ConvertGroup`.
- Repeated constraints of the same type on one field.
- Class-level constraints, such as a custom `@PasswordsMatch` on the bean class.
- Composed constraints (a constraint annotation built from other constraints) and constraints
  with several validators in `validatedBy`.
- Localised messages: only English, `${...}` expressions are not evaluated.
- `initialize(A constraintAnnotation)` in custom validators, and constraint attributes that are
  arrays or annotations, such as `@OneOf({"a", "b"})`: they cannot be passed to `initialize(...)`.
- Group interfaces that extend a declared group only from another compilation unit (library):
  they are not visible to the processor.

A custom validator is created with `new`, from the package of the bean: it must be a non-abstract
class with a constructor without parameters, both public unless it shares that package. One that comes from a library must be
compiled with `-parameters`, so that the parameters of its `initialize(...)` keep their names.

These are not reported at build time; they throw `UnsupportedOperationException` when called:

- `validateProperty`, `validateValue` and `getConstraintsForClass` of the generated validator.
- Custom property paths in a validator: `addPropertyNode(...)` and the other node builders of
  `ConstraintValidatorContext`. `buildConstraintViolationWithTemplate(...).addConstraintViolation()`
  works.

## Build

```sh
mvn clean install
```

## License

Apache License 2.0, see [LICENSE](LICENSE).
