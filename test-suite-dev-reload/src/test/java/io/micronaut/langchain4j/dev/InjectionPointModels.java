/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.langchain4j.dev;

import dev.langchain4j.http.client.HttpClientBuilder;
import dev.langchain4j.http.client.jdk.JdkHttpClient;
import io.micronaut.context.BeanRegistration;
import io.micronaut.context.annotation.Context;
import io.micronaut.context.annotation.EachBean;
import io.micronaut.context.annotation.EachProperty;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Parameter;
import io.micronaut.context.annotation.Primary;
import io.micronaut.context.annotation.Prototype;
import io.micronaut.context.annotation.Requires;
import io.micronaut.context.annotation.Retain;
import io.micronaut.context.event.BeanCreatedEvent;
import io.micronaut.context.event.BeanCreatedEventListener;
import io.micronaut.langchain4j.dev.disabled.DisabledSettings;
import jakarta.inject.Named;
import jakarta.inject.Singleton;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Beans that a retained bean is made from, received as the context injects them: the tests treat the class of one of
 * them, or of the factory that produces it, as a class of the application, and check whether the retained bean is
 * left to the context.
 */
final class InjectionPointModels {

    private InjectionPointModels() {
    }

    /**
     * A builder of an HTTP client named as the model {@code other} is, as a library may produce.
     */
    @Factory
    @Requires(property = "test.primary-http-client", value = "true")
    static class NamedHttpClientBuilderFactory {
        @Prototype
        @Named("other")
        HttpClientBuilder namedHttpClientBuilder() {
            return JdkHttpClient.builder();
        }
    }

    /**
     * The primary builder of an HTTP client, which an unqualified injection point receives.
     */
    @Factory
    @Requires(property = "test.primary-http-client", value = "true")
    static class PrimaryHttpClientBuilderFactory {
        @Prototype
        @Primary
        HttpClientBuilder primaryHttpClientBuilder() {
            return JdkHttpClient.builder();
        }
    }

    /**
     * A configuration of a name, which it receives from the path of its properties.
     */
    @EachProperty("test.named-things")
    @Requires(property = "test.named-things")
    static class NamedThing {
        private final String name;

        NamedThing(@Parameter String name) {
            this.name = name;
        }

        String name() {
            return name;
        }
    }

    /**
     * A string bean named as a configuration is.
     */
    @Factory
    @Requires(property = "test.named-things")
    static class NamedStrings {
        @Singleton
        @Named("other")
        String other() {
            return "a string of the name other";
        }
    }

    /**
     * Customizers by kind, which a factory supplies as one map.
     */
    @Factory
    @Requires(property = "test.keyed-customizers", value = "true")
    static class KeyedCustomizers {
        @Singleton
        Map<Kind, Customizer> customizersByKind() {
            return Map.of(Kind.FIRST, new Customizer() { });
        }
    }

    /**
     * Customizers by name, which a factory supplies as one map.
     */
    @Factory
    @Requires(property = "test.named-customizers", value = "true")
    static class NamedCustomizers {
        @Singleton
        Map<String, Customizer> customizersByName() {
            return Map.of("first", new Customizer() { });
        }
    }

    /**
     * A customizer of its own, outside the map.
     */
    @Singleton
    @Requires(property = "test.standalone-customizer", value = "true")
    static class StandaloneCustomizer implements Customizer {
    }

    /**
     * A customizer of {@link Foo}.
     */
    @Singleton
    @Requires(property = "test.typed-customizers", value = "true")
    static class ForFoo implements Typed<Foo> {
    }

    /**
     * A customizer of {@link Bar}.
     */
    @Singleton
    @Requires(property = "test.typed-customizers", value = "true")
    static class ForBar implements Typed<Bar> {
    }

    /**
     * A listener of strings, the type of the name a configuration receives from the path of its properties.
     */
    @Singleton
    @Requires(property = "test.named-things")
    static class StringListener implements BeanCreatedEventListener<String> {
        @Override
        public String onCreated(BeanCreatedEvent<String> event) {
            return event.getBean();
        }
    }

    /**
     * Customizers by name, which a library supplies as the primary map.
     */
    @Factory
    @Requires(property = "test.sorted-customizers", value = "true")
    static class PrimaryCustomizerMap {
        @Singleton
        @Primary
        Map<String, Customizer> primaryCustomizers() {
            return Map.of("primary", new Customizer() { });
        }
    }

    /**
     * Customizers by name, which the application supplies as a sorted map.
     */
    @Factory
    @Requires(property = "test.sorted-customizers", value = "true")
    static class SortedCustomizerMap {
        @Singleton
        SortedMap<String, Customizer> sortedCustomizers() {
            return new TreeMap<>(Map.of("sorted", new Customizer() { }));
        }
    }

    /**
     * Customizers a factory supplies as one iterable.
     */
    @Factory
    @Requires(property = "test.iterable-customizers", value = "true")
    static class IterableCustomizers {
        @Singleton
        Iterable<Customizer> iterableCustomizers() {
            return List.of(new Customizer() { });
        }
    }

    /**
     * Settings of a kind, none of which is configured.
     */
    @EachProperty("test.kinded-settings")
    static class Settings {
    }

    /**
     * Settings by name, which the application supplies as one map.
     */
    @Factory
    @Requires(property = "test.supplied-settings", value = "true")
    static class SuppliedSettings {
        @Singleton
        Map<String, Settings> suppliedSettings() {
            return Map.of("FIRST", new Settings());
        }
    }

    /**
     * A stereotype of {@code @EachProperty} the class it annotates does not retain at runtime.
     */
    @EachProperty("test.stereotyped-settings")
    @Retention(RetentionPolicy.CLASS)
    @interface EachStereotyped {
    }

    /**
     * Settings of a kind, through a stereotype the class does not retain, none of which is configured.
     */
    @EachStereotyped
    static class StereotypedSettings {
    }

    /**
     * Stereotyped settings by name, which the application supplies as one map.
     */
    @Factory
    @Requires(property = "test.supplied-stereotyped-settings", value = "true")
    static class SuppliedStereotypedSettings {
        @Singleton
        Map<String, StereotypedSettings> suppliedStereotypedSettings() {
            return Map.of("FIRST", new StereotypedSettings());
        }
    }

    /**
     * Settings of a disabled bean configuration by name, which the application supplies as one map.
     */
    @Factory
    @Requires(property = "test.supplied-disabled-settings", value = "true")
    static class SuppliedDisabledSettings {
        @Singleton
        Map<String, DisabledSettings> suppliedDisabledSettings() {
            return Map.of("FIRST", new DisabledSettings());
        }
    }

    /**
     * The retained beans, marked as those of LangChain4j are.
     */
    @Factory
    static class Retained {
        @Context
        @Retain
        @RetainedByLangChain4j
        @EachBean(NamedThing.class)
        @Requires(property = "test.named-things")
        Made madeForThing(NamedThing thing) {
            return new Made(thing.name());
        }

        @Context
        @Retain
        @RetainedByLangChain4j
        @Requires(property = "test.keyed-customizers", value = "true")
        Made madeWithKeyedCustomizers(Map<Kind, Customizer> customizers) {
            return new Made(customizers.keySet().toString());
        }

        @Context
        @Retain
        @RetainedByLangChain4j
        @Requires(property = "test.named-customizers", value = "true")
        Made madeWithNamedCustomizers(Map<String, Customizer> customizers) {
            return new Made(customizers.keySet().toString());
        }

        @Context
        @Retain
        @RetainedByLangChain4j
        @Requires(property = "test.typed-customizers", value = "true")
        Made madeWithTypedCustomizers(List<Typed<Foo>> customizers) {
            return new Made(String.valueOf(customizers.size()));
        }

        @Context
        @Retain
        @RetainedByLangChain4j
        @Requires(property = "test.sorted-customizers", value = "true")
        Made madeWithSortedCustomizers(SortedMap<String, Customizer> customizers) {
            return new Made(customizers.keySet().toString());
        }

        @Context
        @Retain
        @RetainedByLangChain4j
        @Requires(property = "test.registered-customizers", value = "true")
        Made madeWithRegisteredCustomizers(List<BeanRegistration<Customizer>> customizers) {
            return new Made(String.valueOf(customizers.size()));
        }

        @Context
        @Retain
        @RetainedByLangChain4j
        @Requires(property = "test.iterable-customizers", value = "true")
        Made madeWithIterableCustomizers(Iterable<Customizer> customizers) {
            int count = 0;
            for (Customizer ignored : customizers) {
                count++;
            }
            return new Made(String.valueOf(count));
        }

        @Context
        @Retain
        @RetainedByLangChain4j
        @Requires(property = "test.kinded-settings-model", value = "true")
        Made madeWithKindedSettings(Map<Kind, Settings> settings) {
            return new Made(settings.keySet().toString());
        }

        @Context
        @Retain
        @RetainedByLangChain4j
        @Requires(property = "test.stereotyped-settings-model", value = "true")
        Made madeWithStereotypedSettings(Map<Kind, StereotypedSettings> settings) {
            return new Made(settings.keySet().toString());
        }

        @Context
        @Retain
        @RetainedByLangChain4j
        @Requires(property = "test.disabled-settings-model", value = "true")
        Made madeWithDisabledSettings(Map<Kind, DisabledSettings> settings) {
            return new Made(settings.keySet().toString());
        }
    }

    /**
     * What customizes a bean.
     */
    interface Customizer {
    }

    /**
     * What customizes a bean of a type.
     *
     * @param <T> The type
     */
    interface Typed<T> {
    }

    /**
     * The kinds of customizers.
     */
    enum Kind {
        FIRST
    }

    /**
     * A type customized.
     */
    record Foo() {
    }

    /**
     * Another type customized.
     */
    record Bar() {
    }

    /**
     * A retained bean.
     *
     * @param description What it was made from
     */
    record Made(String description) {
    }
}
