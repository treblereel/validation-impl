# Project Infrastructure Initialization Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Initialize the validation-impl project with git, corrected Maven coordinates, test infrastructure, CLAUDE.md, protocols directory, and README — all in a single commit.

**Architecture:** Multi-module Maven project with `common` (J2CL/GWT-compatible runtime) and `processor` (JVM-only annotation processor using Freemarker templates and auto-service). Java 21, JUnit 5 for testing.

**Tech Stack:** Java 21, Maven, JUnit 5.14.4, Freemarker 2.3.30, Google Auto Service 1.1.1, Google Auto Common 1.2.2

## Global Constraints

- GroupId: `org.treblereel.gwt.jakarta.validation`
- Package: `org.treblereel.gwt.jakarta.validation`
- Java version: 21
- No reflection in `common` module or generated code
- `processor` module is JVM-only
- Single commit for all changes

---

### Task 1: Initialize Git, Fix Maven Coordinates, Clean Skeleton

**Files:**
- Modify: `pom.xml`
- Modify: `common/pom.xml`
- Modify: `processor/pom.xml`
- Modify: `.gitignore`
- Delete: `common/src/main/java/org/treblereel/gwt/nio/Main.java`
- Delete: `processor/src/main/java/org/treblereel/gwt/nio/Main.java`
- Delete: `common/src/main/java/org/treblereel/gwt/nio/` (directory)
- Delete: `processor/src/main/java/org/treblereel/gwt/nio/` (directory)
- Create: `common/src/main/java/org/treblereel/gwt/jakarta/validation/.gitkeep`
- Create: `common/src/test/java/org/treblereel/gwt/jakarta/validation/.gitkeep`
- Create: `processor/src/main/java/org/treblereel/gwt/jakarta/validation/.gitkeep`
- Create: `processor/src/test/java/org/treblereel/gwt/jakarta/validation/.gitkeep`
- Create: `processor/src/main/resources/templates/.gitkeep`

**Interfaces:**
- Consumes: nothing
- Produces: working Maven multi-module project with correct coordinates, builds with `mvn clean install`

- [ ] **Step 1: Initialize git repository**

Run:
```bash
cd /Users/treblereel/workspace/jakarta/validation-impl
git init
```

Expected: `Initialized empty Git repository`

- [ ] **Step 2: Replace parent pom.xml**

Replace the full content of `pom.xml` with:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>org.treblereel.gwt.jakarta.validation</groupId>
    <artifactId>validation-impl</artifactId>
    <version>1.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <modules>
        <module>common</module>
        <module>processor</module>
    </modules>

    <properties>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <maven.compiler.release>21</maven.compiler.release>

        <junit.version>5.14.4</junit.version>
        <freemarker.version>2.3.30</freemarker.version>
        <auto.service.version>1.1.1</auto.service.version>
        <auto.common.version>1.2.2</auto.common.version>
        <jakarta.validation.api.version>4.0.0.1</jakarta.validation.api.version>

        <maven.compiler.plugin.version>3.13.0</maven.compiler.plugin.version>
        <maven.surefire.plugin.version>3.5.6</maven.surefire.plugin.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.junit</groupId>
                <artifactId>junit-bom</artifactId>
                <version>${junit.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-compiler-plugin</artifactId>
                    <version>${maven.compiler.plugin.version}</version>
                    <configuration>
                        <release>${maven.compiler.release}</release>
                    </configuration>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-surefire-plugin</artifactId>
                    <version>${maven.surefire.plugin.version}</version>
                </plugin>
            </plugins>
        </pluginManagement>
    </build>
</project>
```

- [ ] **Step 3: Replace common/pom.xml**

Replace the full content of `common/pom.xml` with:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>org.treblereel.gwt.jakarta.validation</groupId>
        <artifactId>validation-impl</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>

    <artifactId>common</artifactId>

    <dependencies>
        <dependency>
            <groupId>org.treblereel.gwt.jakarta</groupId>
            <artifactId>jakarta4g-validation-api</artifactId>
            <version>${jakarta.validation.api.version}</version>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 4: Replace processor/pom.xml**

Replace the full content of `processor/pom.xml` with:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>org.treblereel.gwt.jakarta.validation</groupId>
        <artifactId>validation-impl</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>

    <artifactId>processor</artifactId>

    <dependencies>
        <dependency>
            <groupId>org.treblereel.gwt.jakarta.validation</groupId>
            <artifactId>common</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>org.freemarker</groupId>
            <artifactId>freemarker</artifactId>
            <version>${freemarker.version}</version>
        </dependency>
        <dependency>
            <groupId>com.google.auto.service</groupId>
            <artifactId>auto-service</artifactId>
            <version>${auto.service.version}</version>
        </dependency>
        <dependency>
            <groupId>com.google.auto</groupId>
            <artifactId>auto-common</artifactId>
            <version>${auto.common.version}</version>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 5: Update .gitignore**

Append to `.gitignore`:

```
### Claude Code ###
.claude/
.mcp.json
```

- [ ] **Step 6: Delete placeholder files and create package directories**

Run:
```bash
cd /Users/treblereel/workspace/jakarta/validation-impl

# Delete old package directories (includes placeholder Main.java)
rm -rf common/src/main/java/org/treblereel/gwt/nio
rm -rf processor/src/main/java/org/treblereel/gwt/nio

# Create new package directories with .gitkeep for git tracking
mkdir -p common/src/main/java/org/treblereel/gwt/jakarta/validation
touch common/src/main/java/org/treblereel/gwt/jakarta/validation/.gitkeep

mkdir -p common/src/test/java/org/treblereel/gwt/jakarta/validation
touch common/src/test/java/org/treblereel/gwt/jakarta/validation/.gitkeep

mkdir -p processor/src/main/java/org/treblereel/gwt/jakarta/validation
touch processor/src/main/java/org/treblereel/gwt/jakarta/validation/.gitkeep

mkdir -p processor/src/test/java/org/treblereel/gwt/jakarta/validation
touch processor/src/test/java/org/treblereel/gwt/jakarta/validation/.gitkeep

# Freemarker templates directory
mkdir -p processor/src/main/resources/templates
touch processor/src/main/resources/templates/.gitkeep
```

- [ ] **Step 7: Verify Maven build succeeds**

Run:
```bash
cd /Users/treblereel/workspace/jakarta/validation-impl
mvn clean install -q
```

Expected: `BUILD SUCCESS` with no errors. Both modules compile, surefire runs (0 tests).

---

### Task 2: Create CLAUDE.md, README, and Protocols Directory

**Files:**
- Create: `CLAUDE.md`
- Create: `README.md`
- Create: `docs/protocols/INDEX.md`
- Create: `docs/protocols/universal/INDEX.md`
- Create: `docs/protocols/validation-impl/INDEX.md`

**Interfaces:**
- Consumes: working Maven project from Task 1
- Produces: project documentation and protocol structure

- [ ] **Step 1: Create CLAUDE.md**

Create `CLAUDE.md` at project root:

```markdown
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
```

- [ ] **Step 2: Create README.md**

Create `README.md` at project root:

```markdown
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
```

- [ ] **Step 3: Create protocols directory structure**

Create `docs/protocols/INDEX.md`:

```markdown
# Protocols — validation-impl

Navigation hub for project protocols.

## Universal

Rules applicable to any project using this tech stack.

| File | Rule Summary | Applies To |
|------|-------------|------------|

See [universal/INDEX.md](universal/INDEX.md) for full listing.

## Platform (validation-impl)

Rules specific to this project's architecture.

| File | Rule Summary | Applies To |
|------|-------------|------------|

See [validation-impl/INDEX.md](validation-impl/INDEX.md) for full listing.
```

Create `docs/protocols/universal/INDEX.md`:

```markdown
# Universal Protocols

Rules applicable to any project using this tech stack.

| File | Rule Summary | Applies To |
|------|-------------|------------|
```

Create `docs/protocols/validation-impl/INDEX.md`:

```markdown
# validation-impl Protocols

Rules specific to validation-impl architecture.

| File | Rule Summary | Applies To |
|------|-------------|------------|
```

- [ ] **Step 4: Commit everything**

Run:
```bash
cd /Users/treblereel/workspace/jakarta/validation-impl
git add -A
git commit -m "Initialize project infrastructure

- Fix groupId/package from org.treblereel.gwt.nio to org.treblereel.gwt.jakarta.validation
- Add JUnit 5.14.4, Freemarker 2.3.30, Auto Service 1.1.1, Auto Common 1.2.2
- Configure maven-compiler-plugin 3.13.0 and maven-surefire-plugin 3.5.6
- Add CLAUDE.md, README.md, protocols directory structure
- Remove IntelliJ placeholder Main.java files

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```

Expected: commit created with all project files.

- [ ] **Step 5: Verify final state**

Run:
```bash
cd /Users/treblereel/workspace/jakarta/validation-impl
git log --oneline
mvn clean install -q
```

Expected: one commit in history, `BUILD SUCCESS`.
