# validation-impl

Jakarta Validation implementation for J2CL/GWT.

Generates compile-time validators for beans annotated with `@Validatable`,
with zero runtime reflection.

## Modules

| Module | Purpose |
|--------|---------|
| `common` | Runtime validation types (J2CL/GWT compatible) |
| `processor` | Compile-time annotation processor (JVM only) |

## Prerequisites

- Java 21
- Maven 3.9+

## Build

```sh
mvn clean install
```

## Status

Early development.
