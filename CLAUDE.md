# validation-impl

Jakarta Validation implementation for J2CL/GWT. A compile-time annotation processor
generates validators for beans annotated with `@Validatable`. No reflection at runtime.

## Modules

- **common** — Runtime validation types and base classes. Must be J2CL/GWT compatible.
  No reflection, no JVM-only APIs.
- **processor** — Compile-time annotation processor (JVM-only). Uses Freemarker templates
  for code generation. Registered via Google Auto Service.

## Build

```sh
mvn clean install        # build all
mvn test                 # run all tests
mvn test -pl common      # test common only
mvn test -pl processor   # test processor only
```

## Conventions

- Package: `org.treblereel.gwt.jakarta.validation`
- Java 21, JUnit 5
- Freemarker templates in `processor/src/main/resources/templates/`
- Prefer IntelliJ MCP tools over bash for file operations
