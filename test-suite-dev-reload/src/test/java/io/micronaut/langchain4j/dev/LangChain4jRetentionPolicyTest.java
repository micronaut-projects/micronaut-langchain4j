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

import dev.langchain4j.model.chat.ChatModel;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.BeanRegistration;
import io.micronaut.context.Qualifier;
import io.micronaut.context.reload.BeanRetentionPolicy.Decision;
import io.micronaut.inject.BeanIdentifier;
import io.micronaut.inject.qualifiers.Qualifiers;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

/**
 * The retention policy of the module decides from how a model was made, as the context knows it, and never reads what
 * LangChain4j built: it refuses a model made from a bean that a listener of the application customizes, or that
 * received what resolves through the stopped context, and abstains otherwise.
 */
class LangChain4jRetentionPolicyTest {

    @Test
    void aModelOnAClientThatHoldsNothingOfTheContextIsLeftToTheContext() {
        try (ApplicationContext context = context(Map.of("test.http-client", "jdk"))) {
            assertEquals(Decision.ABSTAIN, new LangChain4jRetentionPolicy(context).decide(registration(context)));
        }
    }

    @Test
    void aModelOnTheMicronautHttpClientIsRefusedSinceItsClientResolvesThroughTheContext() {
        try (ApplicationContext context = context(Map.of())) {
            assertEquals(Decision.REFUSE, new LangChain4jRetentionPolicy(context).decide(registration(context)));
        }
    }

    @Test
    void aModelWhoseBuilderAListenerOfTheApplicationCustomizesIsRefused() {
        try (ApplicationContext context = context(Map.of("test.http-client", "jdk", "test.builder-listener", "true"))) {
            BeanRegistration<?> registration = registration(context);
            // the listener of the test is of the runtime classpath
            assertEquals(Decision.ABSTAIN, new LangChain4jRetentionPolicy(context).decide(registration));
            // as a class of the application, which a restart replaces, it keeps the model from being retained
            assertEquals(Decision.REFUSE, new LangChain4jRetentionPolicy(context, type -> type == OllamaBuilderListener.class).decide(registration));
        }
    }

    @Test
    void aListenerOfANamedModelLeavesThePrimaryModelToTheContext() {
        Map<String, Object> properties = Map.of(
            "test.http-client", "jdk",
            "test.named-listener", "true",
            "langchain4j.ollama.chat-models.other.model-name", "test");
        try (ApplicationContext context = context(properties)) {
            LangChain4jRetentionPolicy policy = new LangChain4jRetentionPolicy(context, type -> type == NamedOllamaConfigurationListener.class);
            BeanRegistration<?> primary = context.findBeanRegistration(context.getBean(ChatModel.class)).orElseThrow();
            BeanRegistration<?> named = context.findBeanRegistration(context.getBean(ChatModel.class, Qualifiers.byName("other"))).orElseThrow();
            assertNotSame(primary.bean(), named.bean());
            // the primary model is made from the default configuration, which the listener does not apply to
            assertEquals(Decision.ABSTAIN, policy.decide(primary));
            assertEquals(Decision.REFUSE, policy.decide(named));
        }
    }

    @Test
    void withoutRecordedDependenciesTheArgumentsOfItsQualifierAreFollowed() {
        Map<String, Object> properties = new HashMap<>();
        properties.put("test.http-client", "jdk");
        properties.put("test.named-listener", "true");
        properties.put("langchain4j.ollama.chat-models.other.model-name", "test");
        properties.put("langchain4j.ollama.base-url", "http://localhost:11434");
        properties.put("langchain4j.ollama.model-name", "test");
        // no dependency graph, as for a model the context adopted: its definitions are followed
        try (ApplicationContext context = ApplicationContext.builder().properties(properties).start()) {
            LangChain4jRetentionPolicy policy = new LangChain4jRetentionPolicy(context, type -> type == NamedOllamaConfigurationListener.class);
            BeanRegistration<?> primary = context.findBeanRegistration(context.getBean(ChatModel.class)).orElseThrow();
            BeanRegistration<?> named = context.findBeanRegistration(context.getBean(ChatModel.class, Qualifiers.byName("other"))).orElseThrow();
            assertEquals(Decision.ABSTAIN, policy.decide(primary));
            assertEquals(Decision.REFUSE, policy.decide(named));
        }
    }

    @Test
    void withoutRecordedDependenciesTheListenersANamedModelReceivesAreFollowedWhateverTheirName() {
        Map<String, Object> properties = new HashMap<>();
        properties.put("test.http-client", "jdk");
        properties.put("test.chat-model-listeners", "true");
        properties.put("langchain4j.ollama.chat-models.other.model-name", "test");
        properties.put("langchain4j.ollama.base-url", "http://localhost:11434");
        properties.put("langchain4j.ollama.model-name", "test");
        // no dependency graph, as for a model the context adopted: its definitions are followed
        try (ApplicationContext context = ApplicationContext.builder().properties(properties).start()) {
            BeanRegistration<?> named = context.findBeanRegistration(context.getBean(ChatModel.class, Qualifiers.byName("other"))).orElseThrow();
            // the configuration of the model receives every listener, not only the one of its name
            assertEquals(Decision.ABSTAIN, new LangChain4jRetentionPolicy(context, type -> false).decide(named),
                "listeners that are not of the application leave the model to the context");
            assertEquals(Decision.REFUSE, new LangChain4jRetentionPolicy(context, type -> type == ChatModelListeners.OfNoName.class).decide(named),
                "a listener of the application of no name keeps the model from being retained");
        }
    }

    @Test
    void withoutRecordedDependenciesTheValuesOfAMapItReceivesAreFollowed() {
        // no dependency graph, as for a model the context adopted: its definitions are followed
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.map-model", "true")).start()) {
            BeanRegistration<?> model = context.findBeanRegistration(context.getBean(MapReceivingModels.Customized.class)).orElseThrow();
            assertEquals(1, ((MapReceivingModels.Customized) model.bean()).customizers().size());
            assertEquals(Decision.ABSTAIN, new LangChain4jRetentionPolicy(context, type -> false).decide(model));
            assertEquals(Decision.REFUSE, new LangChain4jRetentionPolicy(context, type -> type == MapReceivingModels.First.class).decide(model),
                "a customizer of the application in the map it receives keeps the model from being retained");
        }
    }

    @Test
    void withoutRecordedDependenciesTheBeanTheContextSelectsForAnUnqualifiedArgumentIsFollowed() {
        Map<String, Object> properties = new HashMap<>();
        properties.put("test.primary-http-client", "true");
        properties.put("langchain4j.ollama.chat-models.other.model-name", "test");
        properties.put("langchain4j.ollama.base-url", "http://localhost:11434");
        properties.put("langchain4j.ollama.model-name", "test");
        try (ApplicationContext context = ApplicationContext.builder().properties(properties).start()) {
            BeanRegistration<?> named = context.findBeanRegistration(context.getBean(ChatModel.class, Qualifiers.byName("other"))).orElseThrow();
            // the configuration of the model receives the primary builder, not the one of its name
            assertEquals(Decision.ABSTAIN,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.NamedHttpClientBuilderFactory.class).decide(named),
                "a builder of the model's name that the configuration does not receive leaves the model to the context");
            assertEquals(Decision.REFUSE,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.PrimaryHttpClientBuilderFactory.class).decide(named),
                "the primary builder of the application keeps the model from being retained");
        }
    }

    @Test
    void theNameAnEachPropertyBeanReceivesIsNotABean() {
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.named-things.other.enabled", "true")).start()) {
            BeanRegistration<?> made = registration(context, InjectionPointModels.Made.class, Qualifiers.byName("other"));
            assertEquals(Decision.ABSTAIN,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.NamedStrings.class).decide(made),
                "a string of the application of the same name leaves the bean to the context");
        }
    }

    @Test
    void aMapAFactorySuppliesIsFollowedInPlaceOfTheBeansOfItsValues() {
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.keyed-customizers", "true", "test.standalone-customizer", "true")).start()) {
            BeanRegistration<?> made = registration(context, InjectionPointModels.Made.class, null);
            assertEquals("[FIRST]", ((InjectionPointModels.Made) made.bean()).description());
            assertEquals(Decision.ABSTAIN,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.StandaloneCustomizer.class).decide(made),
                "a customizer of the application outside the map leaves the bean to the context");
            assertEquals(Decision.REFUSE,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.KeyedCustomizers.class).decide(made),
                "the map the application supplies keeps the bean from being retained");
        }
    }

    @Test
    void aMapOfNamesAFactorySuppliesIsFollowedInPlaceOfTheBeansOfItsValues() {
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.named-customizers", "true", "test.standalone-customizer", "true")).start()) {
            BeanRegistration<?> made = registration(context, InjectionPointModels.Made.class, null);
            assertEquals("[first]", ((InjectionPointModels.Made) made.bean()).description());
            assertEquals(Decision.ABSTAIN,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.StandaloneCustomizer.class).decide(made),
                "a customizer of the application outside the map leaves the bean to the context");
            assertEquals(Decision.REFUSE,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.NamedCustomizers.class).decide(made),
                "the map the application supplies keeps the bean from being retained");
        }
    }

    @Test
    void aListenerOfTheTypeOfTheNameAnEachPropertyBeanReceivesDoesNotApplyToIt() {
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.named-things.other.enabled", "true")).start()) {
            BeanRegistration<?> made = registration(context, InjectionPointModels.Made.class, Qualifiers.byName("other"));
            assertEquals(Decision.ABSTAIN,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.StringListener.class).decide(made),
                "a listener of strings of the application leaves the bean to the context");
        }
    }

    @Test
    void aSortedMapIsABeanOfItsOwn() {
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.sorted-customizers", "true")).start()) {
            BeanRegistration<?> made = registration(context, InjectionPointModels.Made.class, null);
            assertEquals("[sorted]", ((InjectionPointModels.Made) made.bean()).description());
            assertEquals(Decision.ABSTAIN,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.PrimaryCustomizerMap.class).decide(made),
                "the primary map of a library, which the bean does not receive, leaves it to the context");
            assertEquals(Decision.REFUSE,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.SortedCustomizerMap.class).decide(made),
                "the sorted map the application supplies keeps the bean from being retained");
        }
    }

    @Test
    void theBeansOfRegistrationsInACollectionAreFollowed() {
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.registered-customizers", "true", "test.standalone-customizer", "true")).start()) {
            BeanRegistration<?> made = registration(context, InjectionPointModels.Made.class, null);
            assertEquals("1", ((InjectionPointModels.Made) made.bean()).description());
            assertEquals(Decision.REFUSE,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.StandaloneCustomizer.class).decide(made),
                "a customizer of the application it receives a registration of keeps the bean from being retained");
        }
    }

    @Test
    void anIterableIsABeanOfItsOwn() {
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.iterable-customizers", "true", "test.standalone-customizer", "true")).start()) {
            BeanRegistration<?> made = registration(context, InjectionPointModels.Made.class, null);
            assertEquals("1", ((InjectionPointModels.Made) made.bean()).description());
            assertEquals(Decision.ABSTAIN,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.StandaloneCustomizer.class).decide(made),
                "a customizer of the application outside the iterable leaves the bean to the context");
            assertEquals(Decision.REFUSE,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.IterableCustomizers.class).decide(made),
                "the iterable the application supplies keeps the bean from being retained");
        }
    }

    @Test
    void aMapKeyedByAnEnumOfAnEachPropertyTypeNoneOfWhichIsConfiguredFollowsTheMapTheApplicationSupplies() {
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.kinded-settings-model", "true", "test.supplied-settings", "true")).start()) {
            BeanRegistration<?> made = registration(context, InjectionPointModels.Made.class, null);
            assertEquals("[FIRST]", ((InjectionPointModels.Made) made.bean()).description());
            assertEquals(Decision.REFUSE,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.SuppliedSettings.class).decide(made),
                "the map of names the application supplies keeps the bean from being retained");
        }
    }

    @Test
    void aMapKeyedByAnEnumOfATypeOfAStereotypeNotRetainedAtRuntimeFollowsTheMapTheApplicationSupplies() {
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.stereotyped-settings-model", "true", "test.supplied-stereotyped-settings", "true")).start()) {
            BeanRegistration<?> made = registration(context, InjectionPointModels.Made.class, null);
            assertEquals("[FIRST]", ((InjectionPointModels.Made) made.bean()).description());
            assertEquals(Decision.REFUSE,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.SuppliedStereotypedSettings.class).decide(made),
                "the map of names the application supplies keeps the bean from being retained");
        }
    }

    @Test
    void aMapKeyedByAnEnumOfATypeOfADisabledBeanConfigurationFollowsTheMapTheApplicationSupplies() {
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.disabled-settings-model", "true", "test.supplied-disabled-settings", "true")).start()) {
            BeanRegistration<?> made = registration(context, InjectionPointModels.Made.class, null);
            assertEquals("[FIRST]", ((InjectionPointModels.Made) made.bean()).description());
            assertEquals(Decision.REFUSE,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.SuppliedDisabledSettings.class).decide(made),
                "the map of names the application supplies keeps the bean from being retained");
        }
    }

    @Test
    void theElementsOfACollectionAreFollowedWithTheirTypeArguments() {
        try (ApplicationContext context = ApplicationContext.builder().properties(Map.of("test.typed-customizers", "true")).start()) {
            BeanRegistration<?> made = registration(context, InjectionPointModels.Made.class, null);
            assertEquals("1", ((InjectionPointModels.Made) made.bean()).description());
            assertEquals(Decision.ABSTAIN,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.ForBar.class).decide(made),
                "a customizer of the application of another type argument leaves the bean to the context");
            assertEquals(Decision.REFUSE,
                new LangChain4jRetentionPolicy(context, type -> type == InjectionPointModels.ForFoo.class).decide(made),
                "a customizer of the application in the list keeps the bean from being retained");
        }
    }

    @Test
    void aBeanThisModuleDoesNotRetainIsLeftToTheOtherPolicies() {
        try (ApplicationContext context = context(Map.of("test.http-client", "jdk"))) {
            LangChain4jRetentionPolicy policy = new LangChain4jRetentionPolicy(context, type -> true);
            assertEquals(Decision.ABSTAIN, policy.decide(context.findBeanRegistration(context.getBean(JdkHttpClientBuilderFactory.class)).orElseThrow()));
            assertEquals(Decision.ABSTAIN, policy.decide(new BeanRegistration<>(BeanIdentifier.of("test"), null, "not a model")));
        }
    }

    private static ApplicationContext context(Map<String, Object> properties) {
        Map<String, Object> all = new HashMap<>(properties);
        // the model is built, and never called
        all.put("langchain4j.ollama.base-url", "http://localhost:11434");
        all.put("langchain4j.ollama.model-name", "test");
        return ApplicationContext.builder()
            .properties(all)
            .beanDependencyTrackingEnabled(true)
            .start();
    }

    private static BeanRegistration<?> registration(ApplicationContext context) {
        return context.findBeanRegistration(context.getBean(ChatModel.class)).orElseThrow();
    }

    private static <T> BeanRegistration<?> registration(ApplicationContext context, Class<T> type, @Nullable Qualifier<T> qualifier) {
        return context.findBeanRegistration(context.getBean(type, qualifier)).orElseThrow();
    }
}
