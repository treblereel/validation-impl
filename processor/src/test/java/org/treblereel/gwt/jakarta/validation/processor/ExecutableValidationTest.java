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

import com.google.testing.compile.Compilation;
import com.google.testing.compile.JavaFileObjects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.ToolProvider;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static com.google.testing.compile.CompilationSubject.assertThat;
import static com.google.testing.compile.Compiler.javac;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Validators of method parameters and return values, written by {@link ExecutableValidation} for
 * an integration (here {@link ExecutableValidationTestProcessor}); the bean validators they cascade
 * into come from {@link ValidationProcessor}, as in an application.
 */
class ExecutableValidationTest {

    private static final String IMPORTS = "package t;\n"
            + "import jakarta.validation.*;\n"
            + "import jakarta.validation.constraints.*;\n"
            + "import java.util.*;\n";

    private static final JavaFileObject SVC = JavaFileObjects.forSourceString("t.Svc", "package t;\n"
            + "import java.lang.annotation.*;\n"
            + "@Retention(RetentionPolicy.RUNTIME) public @interface Svc {}\n");

    private static final JavaFileObject ORDER = JavaFileObjects.forSourceString("t.Order", IMPORTS
            + "public class Order {\n"
            + "  @NotBlank private String name;\n"
            + "  public String getName() { return name; }\n"
            + "}\n");

    private static final JavaFileObject RECEIPT = JavaFileObjects.forSourceString("t.Receipt", IMPORTS
            + "public class Receipt {}\n");

    @TempDir
    Path tempDir;

    @BeforeEach
    void clearCalls() {
        ExecutableValidationTestProcessor.CALLS.clear();
    }

    private static Compilation compile(JavaFileObject... sources) {
        return compileWithClasspath(null, sources);
    }

    private static Compilation compileWithClasspath(Path library, JavaFileObject... sources) {
        List<JavaFileObject> all = new ArrayList<>(List.of(SVC, ORDER, RECEIPT));
        all.addAll(List.of(sources));
        var compiler = javac().withProcessors(new ValidationProcessor(),
                new ExecutableValidationTestProcessor());
        if (library != null) {
            List<File> classpath = new ArrayList<>();
            classpath.add(library.toFile());
            for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
                classpath.add(new File(entry));
            }
            compiler = compiler.withClasspath(classpath);
        }
        return compiler.compile(all);
    }

    private static String generated(Compilation compilation, String name) throws IOException {
        // Templates checked out on Windows may have CRLF line ends.
        return compilation.generatedSourceFile(name).orElseThrow().getCharContent(true).toString()
                .replace("\r\n", "\n");
    }

    @Test
    void generatesParameterAndReturnValueValidator() throws IOException {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.OrderService", IMPORTS
                + "@Svc public class OrderService {\n"
                + "  @NotNull public Receipt save(@Valid Order order, @NotBlank String comment) { return null; }\n"
                + "}\n"));

        assertThat(compilation).succeeded();
        String source = generated(compilation, "t.OrderServiceExecutableValidator");
        assertTrue(source.contains("method(\"save\", t.Order.class, java.lang.String.class)"), source);
        assertTrue(source.contains("save_0Parameters("), source);
        assertTrue(source.contains("save_0ReturnValue("), source);
        assertTrue(source.contains("t.OrderValidator.INSTANCE.validateInto("), source);
        assertEquals(List.of("t.OrderServiceExecutableValidator.save_0Parameters(this, p0, p1);",
                "t.OrderServiceExecutableValidator.save_0ReturnValue(this, result);"),
                ExecutableValidationTestProcessor.CALLS);
    }

    @Test
    void constraintsWrittenOnTheTypeAreValidated() throws IOException {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.Tagger", IMPORTS
                + "@Svc public class Tagger {\n"
                + "  public static class In {}\n"
                + "  public void name(java.lang.@NotBlank String name) {}\n"
                + "  public void tag(String @NotEmpty [] tags) {}\n"
                + "  public void in(Tagger.@NotNull In in) {}\n"
                + "  public java.lang.@NotNull String find() { return null; }\n"
                + "}\n"));

        assertThat(compilation).succeeded();
        String source = generated(compilation, "t.TaggerExecutableValidator");
        assertTrue(source.contains("NotBlankValidator") && source.contains("NotEmptyValidator")
                && source.contains("find_3ReturnValue("), source);
        assertEquals(8, ExecutableValidationTestProcessor.CALLS.size(), String.valueOf(ExecutableValidationTestProcessor.CALLS));
    }

    @Test
    void containerElementConstraintOnParameterIsRejected() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.Names", IMPORTS
                + "@Svc public class Names { public void names(List<@NotBlank String> names) {} }\n"));

        assertThat(compilation).hadErrorContaining("Container element constraints such as List<@NotBlank String>"
                + " are not supported yet (parameter 'names')");
    }

    @Test
    void containerElementValidOnReturnValueIsRejected() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.Finder", IMPORTS
                + "@Svc public class Finder { public Optional<@Valid Order> find() { return Optional.empty(); } }\n"));

        assertThat(compilation).hadErrorContaining("Container element constraints such as List<@NotBlank String>"
                + " are not supported yet (return value of 'find')");
    }

    @Test
    void privateTypeInSignatureIsRejected() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.Vault", IMPORTS
                + "@Svc public class Vault {\n"
                + "  private static class Secret {}\n"
                + "  public void use(@NotNull Secret s) {}\n"
                + "}\n"));

        assertThat(compilation).hadErrorContaining("Type t.Vault.Secret of parameter 's' is not accessible"
                + " from the generated validator in package t");
        assertThat(compilation).hadErrorCount(1);
    }

    @Test
    void classLiteralsLeaveOutTypeUseAnnotations() throws IOException {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.Counter", IMPORTS
                + "@Svc public class Counter {\n"
                + "  public void add(@Min(1) int count, @NotEmpty List<String> names, @NotNull Order[] orders) {}\n"
                + "}\n"));

        assertThat(compilation).succeeded();
        String source = generated(compilation, "t.CounterExecutableValidator");
        assertTrue(source.contains("method(\"add\", int.class, java.util.List.class, t.Order[].class)"), source);
    }

    @Test
    void inheritedInterfaceConstraintsApply() throws IOException {
        Compilation compilation = compile(
                JavaFileObjects.forSourceString("t.Api", IMPORTS
                        + "public interface Api { void save(@Valid Order o); }\n"),
                JavaFileObjects.forSourceString("t.Impl", IMPORTS
                        + "@Svc public class Impl implements Api { public void save(Order o) {} }\n"));

        assertThat(compilation).succeeded();
        String source = generated(compilation, "t.ImplExecutableValidator");
        assertTrue(source.contains("validateInto("), source);
        assertEquals("null", ExecutableValidationTestProcessor.CALLS.get(1));
    }

    @Test
    void overloadsGetDistinctValidatorMethods() throws IOException {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.OrderService", IMPORTS
                + "@Svc public class OrderService {\n"
                + "  public void save(@Valid Order order) {}\n"
                + "  public void save(@Valid Order order, @NotBlank String comment) {}\n"
                + "}\n"));

        assertThat(compilation).succeeded();
        String source = generated(compilation, "t.OrderServiceExecutableValidator");
        assertTrue(source.contains("save_0Parameters("), source);
        assertTrue(source.contains("save_1Parameters("), source);
    }

    @Test
    void overridingMethodMustNotAddParameterConstraints() {
        Compilation compilation = compile(
                JavaFileObjects.forSourceString("t.Api", IMPORTS
                        + "public interface Api { void save(@Valid Order o); }\n"),
                JavaFileObjects.forSourceString("t.Impl", IMPORTS
                        + "@Svc public class Impl implements Api { public void save(@NotNull Order o) {} }\n"));

        assertThat(compilation).hadErrorContaining(
                "Parameter constraints must be declared on the overridden method Api.save, not on Impl.save");
    }

    @Test
    void validOnReturnValueTwiceInOneLineIsAnError() {
        Compilation compilation = compile(
                JavaFileObjects.forSourceString("t.Api", IMPORTS
                        + "public interface Api { @Valid Order find(); }\n"),
                JavaFileObjects.forSourceString("t.Impl", IMPORTS
                        + "@Svc public class Impl implements Api { @Valid public Order find() { return null; } }\n"));

        assertThat(compilation).hadErrorContaining("@Valid is already declared on the return value of Api.find");
    }

    @Test
    void constructorParameterConstraintsAreStillAnError() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.Bean", IMPORTS
                + "public class Bean {\n"
                + "  @NotNull private String name;\n"
                + "  public Bean(@NotNull String name) { this.name = name; }\n"
                + "  public String getName() { return name; }\n"
                + "}\n"));

        assertThat(compilation).hadErrorContaining("Constructor parameter constraints are not supported");
    }

    @Test
    void validateOnExecutionIsAnError() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.OrderService", IMPORTS
                + "@Svc public class OrderService {\n"
                + "  @jakarta.validation.executable.ValidateOnExecution\n"
                + "  public void save(@Valid Order order) {}\n"
                + "}\n"));

        assertThat(compilation).hadErrorContaining("@ValidateOnExecution is not supported yet");
    }

    @Test
    void cascadedLibraryTypeWithoutValidatorIsAnError() throws IOException {
        Path library = tempDir.resolve("lib");
        Path sources = tempDir.resolve("lib-src/lib");
        Files.createDirectories(library);
        Files.createDirectories(sources);
        Path order = sources.resolve("LibOrder.java");
        Files.writeString(order, "package lib;\n"
                + "public class LibOrder {\n"
                + "  @jakarta.validation.constraints.NotBlank private String name;\n"
                + "  public String getName() { return name; }\n"
                + "}\n");
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        int exit = javac.run(null, null, null, "-proc:none", "-d", library.toString(),
                "-classpath", System.getProperty("java.class.path"), order.toString());
        assertEquals(0, exit);

        Compilation compilation = compileWithClasspath(library,
                JavaFileObjects.forSourceString("t.OrderService", IMPORTS
                        + "@Svc public class OrderService { public void save(@Valid lib.LibOrder order) {} }\n"));

        assertThat(compilation).hadErrorContaining(
                "@Valid type lib.LibOrder has no validator; compile it with validation-processor");
    }

    @Test
    void validOnUnconstrainedTypeIsIgnored() throws IOException {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.OrderService", IMPORTS
                + "@Svc public class OrderService {\n"
                + "  public void save(@Valid Receipt receipt, @NotBlank String comment) {}\n"
                + "}\n"));

        assertThat(compilation).succeeded();
        String source = generated(compilation, "t.OrderServiceExecutableValidator");
        assertFalse(source.contains("validateInto("), source);
    }

    @Test
    void plainBeanWithMethodParameterConstraintsNoLongerFails() {
        Compilation compilation = javac().withProcessors(new ValidationProcessor()).compile(ORDER,
                JavaFileObjects.forSourceString("t.Form", IMPORTS
                        + "public class Form {\n"
                        + "  @NotBlank private String name;\n"
                        + "  public String getName() { return name; }\n"
                        + "  public void rename(@NotBlank String name) { this.name = name; }\n"
                        + "}\n"));

        assertThat(compilation).succeeded();
    }

    @Test
    void constructorParameterConstraintsOfAServiceAreAnError() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.OrderService", IMPORTS
                + "@Svc public class OrderService {\n"
                + "  public OrderService(@NotNull String name) {}\n"
                + "  public void run() {}\n"
                + "}\n"));

        assertThat(compilation).hadErrorContaining("Constructor parameter constraints are not supported");
    }

    @Test
    void getterConstraintsOfAServiceAreAnError() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.OrderService", IMPORTS
                + "@Svc public class OrderService {\n"
                + "  @NotNull public String getLast() { return null; }\n"
                + "}\n"));

        assertThat(compilation).hadErrorContaining("annotate the field instead");
    }

    @Test
    void constraintOnVoidMethodIsAnError() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("t.OrderService", IMPORTS
                + "@Svc public class OrderService {\n"
                + "  @NotNull public void run() {}\n"
                + "}\n"));

        assertThat(compilation).hadErrorContaining("@NotNull on void method run has no return value to validate");
    }

    @Test
    void crossParameterConstraintIsAnError() {
        Compilation compilation = compile(
                JavaFileObjects.forSourceString("t.Consistent", IMPORTS
                        + "import java.lang.annotation.*;\n"
                        + "@Constraint(validatedBy = ConsistentValidator.class)\n"
                        + "@Target(ElementType.METHOD) @Retention(RetentionPolicy.RUNTIME)\n"
                        + "public @interface Consistent {\n"
                        + "  String message() default \"inconsistent\";\n"
                        + "  Class<?>[] groups() default {};\n"
                        + "  Class<? extends Payload>[] payload() default {};\n"
                        + "}\n"),
                JavaFileObjects.forSourceString("t.ConsistentValidator", IMPORTS
                        + "import jakarta.validation.constraintvalidation.*;\n"
                        + "@SupportedValidationTarget(ValidationTarget.PARAMETERS)\n"
                        + "public class ConsistentValidator implements ConstraintValidator<Consistent, Object[]> {\n"
                        + "  public boolean isValid(Object[] value, ConstraintValidatorContext context) { return true; }\n"
                        + "}\n"),
                JavaFileObjects.forSourceString("t.OrderService", IMPORTS
                        + "@Svc public class OrderService {\n"
                        + "  @Consistent public String save(String a, String b) { return a; }\n"
                        + "}\n"));

        assertThat(compilation).hadErrorContaining("Cross-parameter constraints are not supported");
    }

    @Test
    void interfaceConstraintsOfAMethodInheritedFromASuperclassApply() throws IOException {
        Compilation compilation = compile(
                JavaFileObjects.forSourceString("t.Base", IMPORTS
                        + "public class Base { public void save(Order o) {} }\n"),
                JavaFileObjects.forSourceString("t.Repo", IMPORTS
                        + "public interface Repo { void save(@Valid Order o); }\n"),
                JavaFileObjects.forSourceString("t.OrderRepo", IMPORTS
                        + "@Svc public class OrderRepo extends Base implements Repo {}\n"));

        assertThat(compilation).succeeded();
        String source = generated(compilation, "t.OrderRepoExecutableValidator");
        assertTrue(source.contains("t.OrderValidator.INSTANCE.validateInto("), source);
    }

    private static final JavaFileObject MAX_WORDS = JavaFileObjects.forSourceString("t.MaxWords", IMPORTS
            + "import java.lang.annotation.*;\n"
            + "@Constraint(validatedBy = MaxWordsValidator.class)\n"
            + "@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})\n"
            + "@Retention(RetentionPolicy.RUNTIME)\n"
            + "public @interface MaxWords {\n"
            + "  int max();\n"
            + "  String message() default \"must have at most {max} words\";\n"
            + "  Class<?>[] groups() default {};\n"
            + "  Class<? extends Payload>[] payload() default {};\n"
            + "}\n");

    private static final JavaFileObject MAX_WORDS_VALIDATOR = JavaFileObjects.forSourceString(
            "t.MaxWordsValidator", IMPORTS
            + "public class MaxWordsValidator implements ConstraintValidator<MaxWords, String> {\n"
            + "  private int max;\n"
            + "  public void initialize(int max) { this.max = max; }\n"
            + "  public boolean isValid(String value, ConstraintValidatorContext context) {\n"
            + "    return value == null || value.trim().split(\"\\\\s+\").length <= max;\n"
            + "  }\n"
            + "}\n");

    @Test
    void customConstraintsOnParametersAndReturnValue() throws IOException {
        Compilation compilation = compile(MAX_WORDS, MAX_WORDS_VALIDATOR,
                JavaFileObjects.forSourceString("t.OrderService", IMPORTS
                        + "@Svc public class OrderService {\n"
                        + "  @MaxWords(max = 3) public String tag(@MaxWords(max = 2) String label) { return label; }\n"
                        + "}\n"));

        assertThat(compilation).succeeded();
        String source = generated(compilation, "t.OrderServiceExecutableValidator");
        assertTrue(source.contains("t.MaxWordsValidator validator = new t.MaxWordsValidator();"), source);
        assertTrue(source.contains("validator.initialize(2);"), source);
        assertTrue(source.contains("validator.initialize(3);"), source);
        assertTrue(source.contains("ConstraintValidatorContextImpl("), source);
        assertTrue(source.contains("\"must have at most {max} words\", value, \"max\", \"2\""), source);
        assertTrue(source.contains("tag_0Parameters("), source);
        assertTrue(source.contains("tag_0ReturnValue("), source);
    }

    @Test
    void customValidatorThatCannotTakeTheParameterTypeIsAnError() {
        Compilation compilation = compile(MAX_WORDS, MAX_WORDS_VALIDATOR,
                JavaFileObjects.forSourceString("t.OrderService", IMPORTS
                        + "@Svc public class OrderService {\n"
                        + "  public void count(@MaxWords(max = 2) Integer words) {}\n"
                        + "}\n"));

        assertThat(compilation).hadErrorContaining(
                "Validator t.MaxWordsValidator cannot validate parameter 'words' of type java.lang.Integer");
    }
}
