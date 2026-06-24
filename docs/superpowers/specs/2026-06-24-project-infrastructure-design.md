# Project Infrastructure Initialization

**Date:** 2026-06-24
**Status:** Approved
**Approach:** Big Bang — single commit

## Overview

Initialize the `validation-impl` project infrastructure: git repo, corrected Maven coordinates, test framework, CLAUDE.md, protocols directory, and README. Everything lands in one commit.

## Project Context

Jakarta Validation implementation for J2CL/GWT. A compile-time annotation processor generates validators for beans annotated with `@Validatable`. Two Maven modules:

- **`common`** — runtime validation types, must be J2CL/GWT compatible (no reflection, no JVM-only APIs)
- **`processor`** — compile-time annotation processor, JVM-only, generates J2CL/GWT-compatible validator code

Depends on `org.treblereel.gwt.jakarta:jakarta4g-validation-api:4.0.0.1`.

## Changes

### 1. Git Initialization

- `git init` at project root
- Initial commit with all infrastructure changes

### 2. GroupId & Package Fix

- Change groupId from `org.treblereel.gwt.nio` to `org.treblereel.gwt.jakarta.validation` in all 3 POMs (parent, common, processor)
- Rename package directories from `org/treblereel/gwt/nio` to `org/treblereel/gwt/jakarta/validation` in both modules
- Delete placeholder `Main.java` files from both modules
- Keep artifactId `validation-impl` for parent, `common` and `processor` for sub-modules

### 3. .gitignore Updates

Add to existing `.gitignore`:
- `.claude/`
- `.mcp.json`

### 4. Maven Test Infrastructure

**Parent POM:**
- Add `dependencyManagement` with JUnit 5 BOM (`junit-bom` 5.14.4)
- Add `maven-surefire-plugin` 3.5.6 (configured for JUnit 5)
- Add `maven-compiler-plugin` 3.13.0 with Java 21 (replacing deprecated `maven.compiler.source/target` properties)

**`common` module:**
- Add `junit-jupiter` dependency (scope `test`)

**`processor` module:**
- Add `junit-jupiter` dependency (scope `test`)
- Add `org.freemarker:freemarker` dependency (code generation templates)
- Add `com.google.auto.service:auto-service` dependency (processor registration)
- Add `com.google.auto:auto-common` dependency (annotation processing utilities)

**Test directories:**
- Create `common/src/test/java/org/treblereel/gwt/jakarta/validation/`
- Create `processor/src/test/java/org/treblereel/gwt/jakarta/validation/`

### 5. CLAUDE.md

Project-level CLAUDE.md at root with:
- Project overview (Jakarta Validation for J2CL/GWT, annotation processor)
- Build commands (`mvn clean install`, `mvn test`, per-module commands)
- Architecture (two modules, their roles and constraints)
- Key constraints (no reflection, no JVM-only APIs in common/generated code)
- Conventions (package naming, Java 21, JUnit 5)
- IntelliJ preference (use IntelliJ MCP tools over bash)

### 6. Protocols Directory

Empty three-tier structure:
```
docs/protocols/
├── INDEX.md
├── universal/
│   └── INDEX.md
└── validation-impl/
    └── INDEX.md
```

No protocol entries — conventions will be captured during implementation.

### 7. README.md

Concise project README:
- Project name and one-line description
- Module structure
- Build prerequisites (Java 21, Maven 3.9+)
- Build & test commands
- Status: early development

## Testing Strategy

After the commit:
- `mvn clean install` must succeed with no errors
- Empty test suites should pass (surefire configured, no tests yet)

## Out of Scope

- CI/CD configuration (no remote yet)
- Issue tracker setup (local git only)
- Checkstyle/enforcer plugins (premature without established conventions)
- Any implementation code
