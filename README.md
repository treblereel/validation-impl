# validation-impl

Jakarta Validation for J2CL and GWT 2. An annotation processor generates a validator for every
bean annotated with `@Validatable` at compile time, so nothing is looked up by reflection at
runtime.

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
@Validatable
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

Each `@Validatable` bean gets a `<Bean>Validator` in the same package. Constrained fields must
have a getter that the validator can call (public, or package-private in the same package).

An interface annotated with `@ValidatorFactory` gets a `<Name>Impl` that dispatches to the right
validator, including subclasses:

```java
@ValidatorFactory
public interface AppValidators {
}

AppValidatorsImpl.INSTANCE.validate(bean);
```

## What is supported

- All built-in constraints of `jakarta4g-validation-api`, with exact numeric comparison
  (`long` beyond 2^53, `BigDecimal`, `BigInteger`; NaN is invalid).
- Custom constraints with a `@Constraint(validatedBy = ...)` validator. Annotation attributes are
  passed to an `initialize` method whose parameter names match them, for example
  `initialize(int max)`. `isValid(value, ConstraintValidatorContext)` may disable the default
  violation and add violations with their own message templates.
- `{attribute}` placeholders in messages.
- Groups, including group interfaces that extend a declared group.
- Constraints inherited from superclasses.
- `@Valid` on beans, `List`/`Set`/`Iterable`, `Map` values, arrays and `Optional`, with property
  paths such as `items[0].name` and `map[key].name`. Cycles in the object graph are detected.

## Not supported yet

Unsupported usages fail the build with an error rather than being silently ignored.

- Constraints on methods, parameters and return values; container-element constraints such as
  `List<@NotNull String>`.
- `@GroupSequence` and `@ConvertGroup`.
- Repeated constraints of the same type on one field.
- Message keys from resource bundles (`{my.key}`).
- `initialize(A constraintAnnotation)` in custom validators.
- Group interfaces that extend a declared group only from another compilation unit (library):
  they are not visible to the processor.

## Build

```sh
mvn clean install
```

The J2CL tests need JDK 21 to build; the plugin's own compiler does not run on newer JDKs.

## License

Apache License 2.0, see [LICENSE](LICENSE).
