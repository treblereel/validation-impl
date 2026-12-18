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

import freemarker.template.Configuration;
import freemarker.template.Template;

import javax.annotation.processing.ProcessingEnvironment;
import javax.tools.Diagnostic;
import javax.tools.FileObject;
import javax.tools.StandardLocation;
import java.io.IOException;
import java.io.StringReader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;

/**
 * The application's {@code ValidationMessages.properties}. Its entries become a generated class
 * that hands them to {@code Messages.add} at runtime, where all message templates are filled in.
 */
final class MessagesFile {

    static final String NAME = "ValidationMessages.properties";
    static final String CLASS = "org.treblereel.gwt.jakarta.validation.ApplicationMessages";

    private MessagesFile() {
    }

    /** The entries of the file on the compile classpath; empty if there is none or it cannot be read. */
    static Map<String, String> read(ProcessingEnvironment env) {
        String content;
        try {
            FileObject file = env.getFiler().getResource(StandardLocation.CLASS_PATH, "", NAME);
            content = file.getCharContent(true).toString();
        } catch (IOException | IllegalArgumentException e) {
            return Map.of(); // no file
        }
        Properties properties = new Properties();
        try {
            properties.load(new StringReader(content));
        } catch (IOException | IllegalArgumentException e) {
            env.getMessager().printMessage(Diagnostic.Kind.ERROR, NAME + " cannot be read: " + e.getMessage());
            return Map.of();
        }
        Map<String, String> entries = new LinkedHashMap<>();
        for (String key : new TreeSet<>(properties.stringPropertyNames())) {
            entries.put(key, properties.getProperty(key));
        }
        return entries;
    }

    /** Generates {@link #CLASS}, whose {@code load()} adds the entries. */
    static void generate(ProcessingEnvironment env, Map<String, String> entries) {
        List<String> pairs = new ArrayList<>();
        entries.forEach((key, text) -> pairs.add("\"" + BeanValidatorGenerator.escapeJavaString(key) + "\", \""
                + BeanValidatorGenerator.escapeJavaString(text) + "\""));
        try {
            Configuration config = new Configuration(Configuration.VERSION_2_3_30);
            config.setClassLoaderForTemplateLoading(MessagesFile.class.getClassLoader(), "templates");
            Template template = config.getTemplate("messages.ftl");
            try (Writer writer = env.getFiler().createSourceFile(CLASS).openWriter()) {
                template.process(Map.of("entries", pairs), writer);
            }
        } catch (Exception e) {
            env.getMessager().printMessage(Diagnostic.Kind.ERROR,
                    "Failed to generate " + CLASS + " from " + NAME + ": " + e.getMessage());
        }
    }
}
