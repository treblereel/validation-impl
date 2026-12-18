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
import org.junit.jupiter.api.Test;

import javax.tools.JavaFileObject;
import java.io.IOException;
import java.io.UncheckedIOException;

import static com.google.testing.compile.CompilationSubject.assertThat;
import static com.google.testing.compile.Compiler.javac;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unsupported features must fail the build with a clear message instead of producing a
 * validator that silently accepts invalid beans.
 */
class ValidationProcessorTest {

    private static final String IMPORTS = "package t;\n"
            + "import jakarta.validation.*;\n"
            + "import jakarta.validation.constraints.*;\n"
            + "import jakarta.validation.groups.Default;\n"
            + "import org.treblereel.gwt.jakarta.validation.Validatable;\n"
            + "import java.lang.annotation.*;\n"
            + "import java.util.*;\n";

    private static Compilation compile(JavaFileObject... sources) {
        return javac().withProcessors(new ValidationProcessor()).compile(sources);
    }

    private static JavaFileObject source(String className, String body) {
        return JavaFileObjects.forSourceString("t." + className, IMPORTS + body);
    }

    private static void assertFails(String expectedError, JavaFileObject... sources) {
        Compilation compilation = compile(sources);
        assertThat(compilation).failed();
        assertThat(compilation).hadErrorContaining(expectedError);
    }

    private static String generated(Compilation compilation, String qualifiedName) {
        try {
            return compilation.generatedSourceFile(qualifiedName).orElseThrow()
                    .getCharContent(true).toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ------------------------------------------------------------------ rejected

    @Test
    void inheritedGetterFromOtherPackageMustBePublic() {
        assertFails("Getter 'getS' declared in p.Parent is not accessible from package 't'",
                JavaFileObjects.forSourceString("p.Parent", "package p; import jakarta.validation.constraints.*;"
                        + " public class Parent { @NotNull String s; protected String getS() { return s; } }"),
                source("Bean", "@Validatable public class Bean extends p.Parent { }"));
    }

    @Test
    void constraintOnInterfaceMethodIsRejected() {
        assertFails("Constraints on methods are not supported; annotate the field instead (t.Named.getName)",
                source("Named", "public interface Named { @NotNull String getName(); }"),
                source("Bean", "@Validatable public class Bean implements Named {"
                        + " String name; public String getName() { return name; } }"));
    }

    @Test
    void groupSequenceIsRejected() {
        assertFails("Group sequences (@GroupSequence) are not supported yet",
                source("Seq", "@GroupSequence({Default.class}) public interface Seq { }"),
                source("Bean", "@Validatable public class Bean { @NotNull String s; public String getS() { return s; } }"));
    }

    @Test
    void convertGroupIsRejected() {
        assertFails("Group conversion (@ConvertGroup) is not supported yet",
                source("G", "public interface G { }"),
                source("Item", "public class Item { @NotNull String s; public String getS() { return s; } }"),
                source("Bean", "@Validatable public class Bean {"
                        + " @Valid @jakarta.validation.groups.ConvertGroup(from = Default.class, to = G.class) Item i;"
                        + " public Item getI() { return i; } }"));
    }

    @Test
    void validatorNotAcceptingFieldTypeIsRejected() {
        assertFails("Validator t.CV cannot validate field 'n' of type java.lang.Integer: its isValid accepts java.lang.String",
                source("C", "@Constraint(validatedBy = CV.class) @Retention(RetentionPolicy.RUNTIME)"
                        + " public @interface C { String message() default \"m\";"
                        + " Class<?>[] groups() default {}; Class<? extends Payload>[] payload() default {}; }"),
                source("CV", "public class CV implements ConstraintValidator<C, String> {"
                        + " public boolean isValid(String s, ConstraintValidatorContext c) { return s != null; } }"),
                source("Bean", "@Validatable public class Bean { @C Integer n; public Integer getN() { return n; } }"));
    }

    @Test
    void constraintOnGetterIsRejected() {
        assertFails("Constraints on methods are not supported; annotate the field instead",
                source("Bean", "@Validatable public class Bean { String s;"
                        + " @NotNull public String getS() { return s; } }"));
    }

    @Test
    void repeatedConstraintIsRejected() {
        assertFails("Repeated constraints (@Pattern.List) are not supported yet",
                source("Bean", "@Validatable public class Bean {"
                        + " @Pattern(regexp = \"a+\") @Pattern(regexp = \"b+\") String s;"
                        + " public String getS() { return s; } }"));
    }

    @Test
    void containerElementConstraintIsRejected() {
        assertFails("Container element constraints such as List<@NotBlank String> are not supported yet",
                source("Bean", "@Validatable public class Bean { List<@NotBlank String> l;"
                        + " public List<String> getL() { return l; } }"));
    }

    @Test
    void composedConstraintIsRejected() {
        assertFails("@Composed has no validator in this implementation",
                source("Composed", "@NotNull @Constraint(validatedBy = {}) @Retention(RetentionPolicy.RUNTIME)"
                        + " public @interface Composed { String message() default \"m\";"
                        + " Class<?>[] groups() default {}; Class<? extends Payload>[] payload() default {}; }"),
                source("Bean", "@Validatable public class Bean { @Composed String s;"
                        + " public String getS() { return s; } }"));
    }

    @Test
    void unsupportedBuiltInAttributeIsRejected() {
        assertFails("Attribute 'regexp' of @Email is not supported by this implementation",
                source("Bean", "@Validatable public class Bean { @Email(regexp = \".*@corp\\\\.com\") String e;"
                        + " public String getE() { return e; } }"));
    }


    @Test
    void initializeParameterNotMatchingAttributeIsRejected() {
        assertFails("Parameter 'arg0' of t.CV.initialize(...) does not match any attribute of @C",
                source("C", "@Constraint(validatedBy = CV.class) @Retention(RetentionPolicy.RUNTIME)"
                        + " public @interface C { String prefix(); String message() default \"m\";"
                        + " Class<?>[] groups() default {}; Class<? extends Payload>[] payload() default {}; }"),
                source("CV", "public class CV implements ConstraintValidator<C, Object> {"
                        + " public void initialize(String arg0) { }"
                        + " public boolean isValid(Object o) { return true; }"
                        + " public boolean isValid(Object o, ConstraintValidatorContext c) { return true; } }"),
                source("Bean", "@Validatable public class Bean { @C(prefix = \"x\") String s;"
                        + " public String getS() { return s; } }"));
    }

    @Test
    void annotationInitializeIsRejected() {
        assertFails("overrides initialize(Annotation), which is never called",
                source("C", "@Constraint(validatedBy = CV.class) @Retention(RetentionPolicy.RUNTIME)"
                        + " public @interface C { String message() default \"m\";"
                        + " Class<?>[] groups() default {}; Class<? extends Payload>[] payload() default {}; }"),
                source("CV", "public class CV implements ConstraintValidator<C, String> {"
                        + " public void initialize(C c) { }"
                        + " public boolean isValid(Object o) { return true; }"
                        + " public boolean isValid(String s, ConstraintValidatorContext c) { return true; } }"),
                source("Bean", "@Validatable public class Bean { @C String s; public String getS() { return s; } }"));
    }

    @Test
    void validOnNestedContainerIsRejected() {
        assertFails("@Valid on field 'l' is not supported for nested containers yet",
                source("Item", "public class Item { @NotNull String s; public String getS() { return s; } }"),
                source("Bean", "@Validatable public class Bean { @Valid List<List<Item>> l;"
                        + " public List<List<Item>> getL() { return l; } }"));
    }

    @Test
    void validOnContainerOfJdkTypesIsRejected() {
        assertFails("@Valid on field 'l' is not supported for elements of JDK types yet",
                source("Bean", "@Validatable public class Bean { @Valid List<String> l;"
                        + " public List<String> getL() { return l; } }"));
    }

    @Test
    void validOnRawContainerIsRejected() {
        assertFails("@Valid on field 'l' is not supported for containers without a concrete element type yet",
                source("Bean", "@Validatable public class Bean { @SuppressWarnings(\"rawtypes\") @Valid List l;"
                        + " @SuppressWarnings(\"rawtypes\") public List getL() { return l; } }"));
    }

    @Test
    void validOnInterfaceIsRejected() {
        assertFails("@Valid on field 'r' is not supported for interface types yet",
                source("Bean", "@Validatable public class Bean { @Valid Runnable r;"
                        + " public Runnable getR() { return r; } }"));
    }

    @Test
    void messageKeyIsRejected() {
        assertFails("Message key {my.key} of @NotNull cannot be resolved: resource bundles are not supported",
                source("Bean", "@Validatable public class Bean { @NotNull(message = \"{my.key}\") String s;"
                        + " public String getS() { return s; } }"));
    }

    @Test
    void nestedBeanIsRejected() {
        assertFails("Nested classes are not supported as validated beans yet",
                source("Outer", "public class Outer { @Validatable public static class Bean {"
                        + " @NotNull String s; public String getS() { return s; } } }"));
    }

    @Test
    void staticFieldConstraintIsRejected() {
        assertFails("Constraints on static field 's' are not supported",
                source("Bean", "@Validatable public class Bean { @NotNull static String s;"
                        + " public static String getS() { return s; } }"));
    }

    @Test
    void privateGetterIsRejected() {
        assertFails("Getter 'getS' of constrained field 's' must not be private",
                source("Bean", "@Validatable public class Bean { @NotNull String s;"
                        + " private String getS() { return s; } }"));
    }

    // ------------------------------------------------------------------ accepted

    @Test
    void explicitDefaultGroupIsKept() {
        Compilation compilation = compile(
                source("G", "public interface G { }"),
                source("Bean", "@Validatable public class Bean {"
                        + " @NotNull(groups = {Default.class, G.class}) String s;"
                        + " public String getS() { return s; } }"));
        assertThat(compilation).succeeded();
        String validator = generated(compilation, "t.BeanValidator");
        assertTrue(validator.contains(
                "_ctx.isActive(jakarta.validation.groups.Default.class) || _ctx.isActive(t.G.class)"),
                validator);
    }

    @Test
    void attributesAreInterpolatedIntoLiteralMessages() {
        Compilation compilation = compile(
                source("Bean", "@Validatable public class Bean {"
                        + " @Size(min = 3, max = 8, message = \"between {min} and {max}, {unknown} kept\") String s;"
                        + " public String getS() { return s; } }"));
        assertThat(compilation).succeeded();
        assertTrue(generated(compilation, "t.BeanValidator").contains("\"between 3 and 8, {unknown} kept\""));
    }

    @Test
    void declarationConstraintsOnArraysAndGenericsAreAccepted() {
        Compilation compilation = compile(
                source("Bean", "@Validatable public class Bean {"
                        + " @Size(min = 1) String[] a; public String[] getA() { return a; }"
                        + " @NotEmpty List<String> l; public List<String> getL() { return l; } }"));
        assertThat(compilation).succeeded();
    }

    @Test
    void customValidatorInStaticNestedClassIsAccepted() {
        Compilation compilation = compile(
                source("Holder", "public class Holder {"
                        + " public static class CV implements ConstraintValidator<C, Object> {"
                        + " private char c; public void initialize(char c) { this.c = c; }"
                        + " public boolean isValid(Object o) { return o == null || o.toString().indexOf(c) >= 0; }"
                        + " public boolean isValid(Object o, ConstraintValidatorContext ctx) { return isValid(o); } } }"),
                source("C", "@Constraint(validatedBy = Holder.CV.class) @Retention(RetentionPolicy.RUNTIME)"
                        + " public @interface C { char c(); String message() default \"needs {c}\";"
                        + " Class<?>[] groups() default {}; Class<? extends Payload>[] payload() default {}; }"),
                source("Bean", "@Validatable public class Bean { @C(c = 'x') String s;"
                        + " public String getS() { return s; } }"));
        assertThat(compilation).succeeded();
        String validator = generated(compilation, "t.BeanValidator");
        assertTrue(validator.contains("new t.Holder.CV()") && validator.contains("initialize('x')")
                && validator.contains("\"needs x\""), validator);
    }

    @Test
    void standardTwoArgumentValidatorIsCalledWithContext() {
        Compilation compilation = compile(
                source("C", "@Constraint(validatedBy = CV.class) @Retention(RetentionPolicy.RUNTIME)"
                        + " public @interface C { int limit() default 5; String message() default \"m\";"
                        + " Class<?>[] groups() default {}; Class<? extends Payload>[] payload() default {}; }"),
                source("CV", "public class CV implements ConstraintValidator<C, CharSequence> {"
                        + " public boolean isValid(CharSequence s, ConstraintValidatorContext c) { return s != null; } }"),
                source("Bean", "@Validatable public class Bean { @C String s; public String getS() { return s; } }"));
        assertThat(compilation).succeeded();
        String validator = generated(compilation, "t.BeanValidator");
        assertTrue(validator.contains("ConstraintValidatorContextImpl(\n                            \"m\", \"m\", \"limit\", \"5\")")
                && validator.contains("validator.isValid(bean.getS(), _cvContext)"), validator);
    }

    @Test
    void attributeUsedOnlyInMessageIsAccepted() {
        Compilation compilation = compile(
                source("C", "@Constraint(validatedBy = CV.class) @Retention(RetentionPolicy.RUNTIME)"
                        + " public @interface C { String label() default \"\"; String message() default \"bad {label}\";"
                        + " Class<?>[] groups() default {}; Class<? extends Payload>[] payload() default {}; }"),
                source("CV", "public class CV implements ConstraintValidator<C, Object> {"
                        + " public boolean isValid(Object o) { return o != null; }"
                        + " public boolean isValid(Object o, ConstraintValidatorContext c) { return isValid(o); } }"),
                source("Bean", "@Validatable public class Bean { @C(label = \"code\") String s;"
                        + " public String getS() { return s; } }"));
        assertThat(compilation).succeeded();
        assertTrue(generated(compilation, "t.BeanValidator").contains("\"bad code\""));
    }

    @Test
    void inheritedFieldsAreValidated() {
        Compilation compilation = compile(
                source("Parent", "public class Parent { @NotNull String s; public String getS() { return s; } }"),
                source("Bean", "@Validatable public class Bean extends Parent {"
                        + " @NotNull String s; public String getS() { return s; } @NotNull String t; public String getT() { return t; } }"));
        assertThat(compilation).succeeded();
        String validator = generated(compilation, "t.BeanValidator");
        // the hidden Parent.s keeps its own method next to Bean.s
        assertTrue(validator.contains("validate_s(bean") && validator.contains("validate_s_Bean(bean")
                && validator.contains("validate_t(bean"), validator);
    }

    @Test
    void groupsExtendingDeclaredGroupActivateConstraint() {
        Compilation compilation = compile(
                source("Extended", "public interface Extended extends Default { }"),
                source("Bean", "@Validatable public class Bean { @NotNull String s; public String getS() { return s; } }"));
        assertThat(compilation).succeeded();
        assertTrue(generated(compilation, "t.BeanValidator").contains(
                "_ctx.isActive(jakarta.validation.groups.Default.class) || _ctx.isActive(t.Extended.class)"));
    }

    @Test
    void factoryChecksSubclassesBeforeSuperclasses() {
        Compilation compilation = compile(
                source("A", "@Validatable public class A { @NotNull String s; public String getS() { return s; } }"),
                source("B", "@Validatable public class B extends A { }"),
                source("F", "@org.treblereel.gwt.jakarta.validation.ValidatorFactory public interface F { }"));
        assertThat(compilation).succeeded();
        String factory = generated(compilation, "t.FImpl");
        assertTrue(factory.indexOf("instanceof t.B") < factory.indexOf("instanceof t.A"), factory);
    }

    @Test
    void containersAreCascadedWithElementPaths() {
        Compilation compilation = compile(
                source("Item", "public class Item { @NotNull String s; public String getS() { return s; } }"),
                source("ItemList", "public class ItemList extends ArrayList<Item> { }"),
                source("Bean", "@Validatable public class Bean {"
                        + " @Valid ItemList list; public ItemList getList() { return list; }"
                        + " @Valid Set<? extends Item> set; public Set<? extends Item> getSet() { return set; }"
                        + " @Valid Map<String, Item> map; public Map<String, Item> getMap() { return map; }"
                        + " @Valid Item[] array; public Item[] getArray() { return array; }"
                        + " @Valid Optional<Item> opt; public Optional<Item> getOpt() { return opt; } }"));
        assertThat(compilation).succeeded();
        String validator = generated(compilation, "t.BeanValidator");
        assertTrue(validator.contains("(t.Item) _element, _ctx, _container.atIndex(_i)")
                && validator.contains("(t.Item) _element, _ctx, _container.inIterable()")
                && validator.contains("_container.atKey(_entry.getKey())")
                && validator.contains("(t.Item) _nested[_i], _ctx, _container.atIndex(_i)")
                && validator.contains("(t.Item) _nested.get(), _ctx"), validator);
    }

    @Test
    void exclusiveDecimalBoundsDropOrEqualTo() {
        Compilation compilation = compile(
                source("Bean", "@Validatable public class Bean {"
                        + " @DecimalMin(value = \"5\", inclusive = false) @DecimalMax(value = \"9\", inclusive = false) Double d;"
                        + " public Double getD() { return d; } }"));
        assertThat(compilation).succeeded();
        String validator = generated(compilation, "t.BeanValidator");
        assertTrue(validator.contains("\"must be greater than 5\"") && validator.contains("\"must be less than 9\""),
                validator);
    }

    @Test
    void factoryInDefaultPackageCompiles() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("F",
                "@org.treblereel.gwt.jakarta.validation.ValidatorFactory interface F { }"));
        assertThat(compilation).succeeded();
    }
}
