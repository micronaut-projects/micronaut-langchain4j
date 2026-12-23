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

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.BeanWatchNotifier;
import io.micronaut.context.WatchableBeanContext;
import io.micronaut.context.reload.ClassChange;
import io.micronaut.context.reload.ClassChangeEvent;
import io.micronaut.context.reload.ReloadStrategy;
import io.micronaut.dev.tck.ReloadHarness;
import io.micronaut.dev.tck.ReloadTck;
import io.micronaut.inject.qualifiers.Qualifiers;
import io.micronaut.langchain4j.interceptor.AiServiceInterceptor;
import io.micronaut.langchain4j.testutils.OllamaUtils;
import io.micronaut.langchain4j.tools.ToolRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs applications that use LangChain4j through the development runtime and restarts them. A model whose HTTP client
 * holds nothing of the context is kept across a restart until a change under its {@code langchain4j} prefix releases
 * it; a model on the Micronaut HTTP client, which resolves its client through the context, is created again. The AI
 * services and tools of each generation are its own, and nothing of a retired generation stays reachable.
 */
class LangChain4jReloadTest {

    private static final String GREETER = """
        package example;

        @jakarta.inject.Singleton
        public class Greeter {
            public String greet() {
                return "%s";
            }
        }
        """;

    private static final String TOOLS = """
        package example;

        import dev.langchain4j.agent.tool.Tool;
        import jakarta.inject.Singleton;

        @Singleton
        public class Answers {
            @Tool("Answers the question")
            public String answer() {
                return "%s";
            }
        }
        """;

    /**
     * A tool each instance of which answers differently, so that a test sees which instance an AI service calls.
     */
    private static final String INSTANCE_TOOLS = """
        package example;

        import dev.langchain4j.agent.tool.Tool;
        import jakarta.inject.Singleton;
        import java.util.concurrent.atomic.AtomicInteger;

        @Singleton
        public class Answers {
            private static final AtomicInteger INSTANCES = new AtomicInteger();
            private final String answer = "instance " + INSTANCES.incrementAndGet();

            @Tool("Answers the question")
            public String answer() {
                return answer;
            }
        }
        """;

    /**
     * A listener of the application that customizes the builder of the Ollama chat model, and counts it.
     */
    private static final String BUILDER_LISTENER = """
        package example;

        import dev.langchain4j.model.chat.listener.ChatModelListener;
        import dev.langchain4j.model.ollama.OllamaChatModel;
        import io.micronaut.context.event.BeanCreatedEvent;
        import io.micronaut.context.event.BeanCreatedEventListener;
        import jakarta.inject.Singleton;
        import java.util.List;
        import java.util.concurrent.atomic.AtomicInteger;

        @Singleton
        public class BuilderListener implements BeanCreatedEventListener<OllamaChatModel.OllamaChatModelBuilder> {
            public static final AtomicInteger CUSTOMIZED = new AtomicInteger();

            @Override
            public OllamaChatModel.OllamaChatModelBuilder onCreated(BeanCreatedEvent<OllamaChatModel.OllamaChatModelBuilder> event) {
                CUSTOMIZED.incrementAndGet();
                return event.getBean().listeners(List.of(new ChatModelListener() { }));
            }
        }
        """;

    /**
     * A listener of the application that customizes the HTTP client builder the configuration of the Ollama chat model
     * receives through an injected method, and counts it.
     */
    private static final String HTTP_CLIENT_LISTENER = """
        package example;

        import dev.langchain4j.http.client.HttpClientBuilder;
        import io.micronaut.context.event.BeanCreatedEvent;
        import io.micronaut.context.event.BeanCreatedEventListener;
        import jakarta.inject.Singleton;
        import java.time.Duration;
        import java.util.concurrent.atomic.AtomicInteger;

        @Singleton
        public class HttpClientListener implements BeanCreatedEventListener<HttpClientBuilder> {
            public static final AtomicInteger CUSTOMIZED = new AtomicInteger();

            @Override
            public HttpClientBuilder onCreated(BeanCreatedEvent<HttpClientBuilder> event) {
                CUSTOMIZED.incrementAndGet();
                return event.getBean().connectTimeout(Duration.ofSeconds(1));
            }
        }
        """;

    /**
     * A chat model listener of the application, which the configuration of the Ollama chat model receives in the list
     * of listeners it injects, and which counts the requests it sees.
     */
    private static final String CHAT_MODEL_LISTENER = """
        package example;

        import dev.langchain4j.model.chat.listener.ChatModelListener;
        import dev.langchain4j.model.chat.listener.ChatModelRequestContext;
        import jakarta.inject.Singleton;
        import java.util.concurrent.atomic.AtomicInteger;

        @Singleton
        public class RequestCounter implements ChatModelListener {
            public static final AtomicInteger REQUESTS = new AtomicInteger();

            @Override
            public void onRequest(ChatModelRequestContext requestContext) {
                REQUESTS.incrementAndGet();
            }
        }
        """;

    /**
     * A factory of the application that produces a string, the type of values the configuration of a model is bound
     * from, such as its base URL.
     */
    private static final String STRING_FACTORY = """
        package example;

        import io.micronaut.context.annotation.Factory;
        import jakarta.inject.Named;
        import jakarta.inject.Singleton;

        @Factory
        public class Strings {
            @Singleton
            @Named("greeting")
            String greeting() {
                return "hello";
            }
        }
        """;

    private static final String MODEL_DECORATOR = """
        package example;

        import dev.langchain4j.model.chat.ChatModel;
        import dev.langchain4j.model.chat.request.ChatRequest;
        import dev.langchain4j.model.chat.response.ChatResponse;
        import io.micronaut.context.event.BeanCreatedEvent;
        import io.micronaut.context.event.BeanCreatedEventListener;
        import jakarta.inject.Singleton;

        @Singleton
        public class ModelDecorator implements BeanCreatedEventListener<ChatModel> {
            @Override
            public ChatModel onCreated(BeanCreatedEvent<ChatModel> event) {
                return new Decorated(event.getBean());
            }

            public record Decorated(ChatModel delegate) implements ChatModel {
                @Override
                public ChatResponse chat(ChatRequest request) {
                    return delegate.chat(request);
                }
            }
        }
        """;

    private static final String FAILING = """
        package example;

        import io.micronaut.context.annotation.Context;

        @Context
        public class Failing {
            public Failing() {
                throw new IllegalStateException("this generation does not start");
            }
        }
        """;

    private static final String FAILING_ON_STARTUP = """
        package example;

        import io.micronaut.context.event.ApplicationEventListener;
        import io.micronaut.context.event.StartupEvent;
        import jakarta.inject.Singleton;

        @Singleton
        public class FailingOnStartup implements ApplicationEventListener<StartupEvent> {
            @Override
            public void onApplicationEvent(StartupEvent event) {
                throw new IllegalStateException("this generation does not start");
            }
        }
        """;

    private static final String ASSISTANT = """
        package example;

        import dev.langchain4j.service.SystemMessage;
        import io.micronaut.langchain4j.annotation.AiService;

        @AiService(tools = Answers.class)
        public interface Assistant {
            @SystemMessage(%s)
            String chat(String message);
        }
        """;

    private static String ollamaBaseUrl;

    @TempDir
    Path project;

    /**
     * The base URL of Ollama, started on the first test that calls it: the other tests need neither Docker nor a model.
     */
    private static synchronized String ollamaBaseUrl() {
        if (ollamaBaseUrl == null) {
            try {
                ollamaBaseUrl = OllamaUtils.ollamaContainerBaseUrl();
            } catch (java.io.IOException e) {
                throw new AssertionError("Cannot start Ollama", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError("Interrupted while starting Ollama", e);
            }
        }
        return ollamaBaseUrl;
    }

    @Test
    void aModelOnAContextFreeHttpClientIsRetainedUntilItsConfigurationChanges() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            Map<String, String> configuration = ollama();
            configuration.put("test.http-client", "jdk");
            configuration.forEach(harness::property);
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            ChatModel model = harness.context().getBean(ChatModel.class);
            assertAnswers(model);

            harness.source("example.Greeter", GREETER.formatted("second"));
            harness.reload();
            assertEquals(2, harness.generation());
            ReloadTck.assertRetained(harness, model);
            assertSame(model, harness.context().getBean(ChatModel.class));
            assertAnswers(harness.context().getBean(ChatModel.class));

            // a change under langchain4j.ollama, together with a class, restarts the application and releases the model
            configuration.put("langchain4j.ollama.chat-model.temperature", "0.1");
            harness.resource("application.properties", properties(configuration));
            harness.source("example.Greeter", GREETER.formatted("third"));
            harness.reload();
            assertEquals(3, harness.generation());
            ChatModel released = harness.context().getBean(ChatModel.class);
            assertNotSame(model, released);
            assertAnswers(released);
            model = null;
            released = null;

            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void aModelOnTheMicronautHttpClientIsCreatedAgain() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            ollama().forEach(harness::property);
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            ChatModel model = harness.context().getBean(ChatModel.class);
            assertAnswers(model);

            harness.source("example.Greeter", GREETER.formatted("second"));
            harness.reload();
            assertEquals(2, harness.generation());
            // it would resolve its client through the stopped context
            ChatModel second = harness.context().getBean(ChatModel.class);
            assertNotSame(model, second);
            assertAnswers(second);
            model = null;
            second = null;

            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void theNextGenerationUsesItsOwnToolsAndAiServices() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("test.chat-model", "scripted");
            harness.source("example.Answers", TOOLS.formatted("first"));
            harness.source("example.Assistant", ASSISTANT.formatted("\"system one\""));
            harness.start();
            assertEquals("first|system one", chat(harness.context(), "question"));

            harness.source("example.Answers", TOOLS.formatted("second"));
            harness.source("example.Assistant", ASSISTANT.formatted("\"system two\""));
            harness.reload();
            assertEquals(2, harness.generation());
            assertEquals("second|system two", chat(harness.context(), "question"));

            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void aPromptReadFromAResourceIsReadAgainOnTheNextCall() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("test.chat-model", "scripted");
            harness.source("example.Answers", TOOLS.formatted("first"));
            harness.source("example.Assistant", ASSISTANT.formatted("fromResource = \"/prompts/system.txt\""));
            harness.resource("prompts/system.txt", "prompt one");
            harness.start();
            assertEquals("first|prompt one", chat(harness.context(), "question"));

            harness.resource("prompts/system.txt", "prompt two");
            harness.reload();
            assertEquals(1, harness.generation(), "the running generation reads the edited prompt");
            assertEquals("first|prompt two", chat(harness.context(), "question"));
        }
    }

    @Test
    void aClassLoaderRetiredInPlaceRebuildsTheAiServices() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("test.chat-model", "scripted");
            harness.source("example.Answers", TOOLS.formatted("first"));
            harness.source("example.Assistant", ASSISTANT.formatted("\"system one\""));
            harness.start();
            assertEquals("first|system one", chat(harness.context(), "question"));
            AiServiceInterceptor interceptor = harness.context().getBean(AiServiceInterceptor.class);
            Object assistant = harness.context().getBean(type(harness.context(), "example.Assistant"));

            retireLoaderInPlace(harness);

            assertEquals(1, harness.generation(), "the application did not restart");
            assertNotSame(interceptor, harness.context().getBean(AiServiceInterceptor.class), "the services it built are dropped");
            assertNotSame(assistant, harness.context().getBean(type(harness.context(), "example.Assistant")), "the AI service is created again");
            assertEquals("first|system one", chat(harness.context(), "question"));
        }
    }

    @Test
    void aToolOrAiServiceDefinitionReplacedInPlaceRebuildsTheAiServices() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("test.chat-model", "scripted");
            harness.source("example.Answers", INSTANCE_TOOLS);
            harness.source("example.Assistant", ASSISTANT.formatted("\"system one\""));
            harness.start();
            ApplicationContext context = harness.context();
            assertEquals("instance 1|system one", chat(context, "question"));
            ToolRegistry tools = context.getBean(ToolRegistry.class);
            AiServiceInterceptor interceptor = context.getBean(AiServiceInterceptor.class);

            replaceToolInPlace(context, "example.Answers");

            assertNotSame(tools, context.getBean(ToolRegistry.class), "the tool registry is recreated");
            assertNotSame(interceptor, context.getBean(AiServiceInterceptor.class), "the services it built are dropped");
            assertEquals("instance 2|system one", chat(context, "question"), "the AI service already called calls the replaced tool");
            interceptor = context.getBean(AiServiceInterceptor.class);

            // the tool bean alone created again: the AI service built on the previous one still calls that one
            assertTrue(((WatchableBeanContext) context).recreate(context.getBean(type(context, "example.Answers"))));
            assertEquals("instance 2|system one", chat(context, "question"));
            replaceDefinitionInPlace(context, "example.Assistant");

            assertNotSame(interceptor, context.getBean(AiServiceInterceptor.class), "the AI services are built again");
            assertEquals("instance 3|system one", chat(context, "question"), "the AI service replaced is built on the current tool");
            assertEquals(1, harness.generation(), "the application did not restart");
        }
    }

    @Test
    void aChangedStoreFileRecreatesTheInMemoryEmbeddingStore() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("langchain4j.in-memory.embedding-stores.docs.path", "classpath:stores/docs.json");
            harness.resource("stores/docs.json", store("one"));
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            EmbeddingStore<?> store = harness.context().getBean(EmbeddingStore.class, Qualifiers.byName("docs"));
            assertEquals(1, matches(store));

            harness.resource("stores/docs.json", store("one", "two"));
            harness.reload();
            assertEquals(1, harness.generation(), "the application did not restart");
            EmbeddingStore<?> recreated = harness.context().getBean(EmbeddingStore.class, Qualifiers.byName("docs"));
            assertNotSame(store, recreated);
            assertEquals(2, matches(recreated));
        }
    }

    @Test
    void anotherFileOfTheSamePathUnderAnotherDirectoryLeavesTheStoreAndWhatWasAddedToIt() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("langchain4j.in-memory.embedding-stores.docs.path", "classpath:stores/docs.json");
            harness.resource("stores/docs.json", store("one"));
            harness.resource("archive/stores/docs.json", store("old"));
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            EmbeddingStore<TextSegment> store = docs(harness.context());
            store.add(Embedding.from(new float[] {1, 0}), TextSegment.from("added"));

            harness.resource("archive/stores/docs.json", store("old", "older"));
            harness.reload();
            assertEquals(1, harness.generation(), "the application did not restart");
            assertSame(store, docs(harness.context()), "the store is not read from that file");
            assertEquals(2, matches(store), "what the application added is kept");
        }
    }

    @Test
    void theFileOfAStoreReadFromItsInlineJsonLeavesTheStoreAndWhatWasAddedToIt() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            // the inline JSON wins over the file, as the store is created
            harness.property("langchain4j.in-memory.embedding-stores.docs.json", store("inline"));
            harness.property("langchain4j.in-memory.embedding-stores.docs.path", "classpath:stores/docs.json");
            harness.resource("stores/docs.json", store("file one", "file two"));
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            EmbeddingStore<TextSegment> store = docs(harness.context());
            assertEquals(1, matches(store), "the store is read from the inline JSON");
            store.add(Embedding.from(new float[] {1, 0}), TextSegment.from("added"));

            harness.resource("stores/docs.json", store("file one", "file two", "file three"));
            harness.reload();
            assertEquals(1, harness.generation(), "the application did not restart");
            assertSame(store, docs(harness.context()), "the store is not read from the file");
            assertEquals(2, matches(store), "what the application added is kept");
        }
    }

    @Test
    void aRetainedModelIsCreatedAgainWhenTheNextGenerationAddsAListenerToItsBuilder() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            // the model is built, and never called
            harness.property("langchain4j.ollama.base-url", "http://localhost:11434");
            harness.property("langchain4j.ollama.model-name", "test");
            harness.property("test.http-client", "jdk");
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            ChatModel model = harness.context().getBean(ChatModel.class);

            harness.source("example.Greeter", GREETER.formatted("second"));
            harness.reload();
            assertSame(model, harness.context().getBean(ChatModel.class), "without a listener of the application the model is retained");

            // the generation that retains it does not have the listener, which the next one adds
            harness.source("example.BuilderListener", BUILDER_LISTENER);
            harness.reload();
            assertEquals(3, harness.generation());
            ChatModel recreated = harness.context().getBean(ChatModel.class);
            assertNotSame(model, recreated, "the retained model never received what the new listener gives its builder");
            assertTrue(customized(harness.context()) > 0, "the model is created again from a builder the listener customized");
            model = null;
            recreated = null;

            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void aRetainedModelADecoratorWrapsIsCreatedAgainWhenTheNextGenerationAddsAListenerToItsBuilder() throws ReflectiveOperationException {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("langchain4j.ollama.base-url", "http://localhost:11434");
            harness.property("langchain4j.ollama.model-name", "test");
            harness.property("test.http-client", "jdk");
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            ChatModel model = harness.context().getBean(ChatModel.class);

            // the next generation wraps the model it adopts, and customizes the builder it is made from
            harness.source("example.ModelDecorator", MODEL_DECORATOR);
            harness.source("example.BuilderListener", BUILDER_LISTENER);
            harness.reload();
            ChatModel decorated = harness.context().getBean(ChatModel.class);
            Object delegate = type(harness.context(), "example.ModelDecorator$Decorated").getMethod("delegate").invoke(decorated);
            assertNotSame(model, delegate, "the wrapped model never received what the new listener gives its builder");
            assertTrue(customized(harness.context()) > 0, "the model is created again from a builder the listener customized");
            model = null;
            decorated = null;
            delegate = null;

            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void aModelALibraryWrapsIsCreatedAgainWhenTheNextGenerationAddsAListenerToItsBuilder() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("langchain4j.ollama.base-url", "http://localhost:11434");
            harness.property("langchain4j.ollama.model-name", "test");
            harness.property("test.http-client", "jdk");
            harness.property("test.library-decorator", "true");
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            ChatModel model = ((LibraryModelDecorator.Decorated) harness.context().getBean(ChatModel.class)).delegate();

            harness.source("example.Greeter", GREETER.formatted("second"));
            harness.reload();
            assertSame(model, ((LibraryModelDecorator.Decorated) harness.context().getBean(ChatModel.class)).delegate(),
                "a listener of a library does not keep the model it wraps from being retained");

            harness.source("example.BuilderListener", BUILDER_LISTENER);
            harness.reload();
            ChatModel recreated = ((LibraryModelDecorator.Decorated) harness.context().getBean(ChatModel.class)).delegate();
            assertNotSame(model, recreated, "the wrapped model never received what the new listener gives its builder");
            assertTrue(customized(harness.context()) > 0, "the model is created again from a builder the listener customized");
            model = null;
            recreated = null;

            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void aRetainedModelIsCreatedAgainWhenTheAttemptAfterAFailedStartAddsAListenerToItsBuilder() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("langchain4j.ollama.base-url", "http://localhost:11434");
            harness.property("langchain4j.ollama.model-name", "test");
            harness.property("test.http-client", "jdk");
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            ChatModel model = harness.context().getBean(ChatModel.class);

            // the next generation fails to start, after it adopted the model, which it hands back
            harness.source("example.Failing", FAILING);
            assertThrows(IllegalStateException.class, harness::reload);

            // and so does the attempt after, as it announces its start
            harness.deleteSource("example.Failing");
            harness.source("example.FailingOnStartup", FAILING_ON_STARTUP);
            assertThrows(IllegalStateException.class, harness::reload);

            harness.deleteSource("example.FailingOnStartup");
            harness.source("example.BuilderListener", BUILDER_LISTENER);
            harness.reload();
            ChatModel recreated = harness.context().getBean(ChatModel.class);
            assertNotSame(model, recreated, "the retained model never received what the new listener gives its builder");
            assertTrue(customized(harness.context()) > 0, "the model is created again from a builder the listener customized");
            model = null;
            recreated = null;

            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void aRetainedModelIsCreatedAgainWhenTheNextGenerationAddsAListenerToTheHttpClientBuilderItsConfigurationReceives() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("langchain4j.ollama.base-url", "http://localhost:11434");
            harness.property("langchain4j.ollama.model-name", "test");
            harness.property("test.http-client", "jdk");
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            ChatModel model = harness.context().getBean(ChatModel.class);

            harness.source("example.Greeter", GREETER.formatted("second"));
            harness.reload();
            assertSame(model, harness.context().getBean(ChatModel.class), "without a listener of the application the model is retained");

            // the configuration receives the HTTP client builder through an injected method, not its constructor
            harness.source("example.HttpClientListener", HTTP_CLIENT_LISTENER);
            harness.reload();
            assertEquals(3, harness.generation());
            ChatModel recreated = harness.context().getBean(ChatModel.class);
            assertNotSame(model, recreated, "the retained model never received the HTTP client the new listener customizes");
            assertTrue(counted(harness.context(), "example.HttpClientListener", "CUSTOMIZED") > 0,
                "the model is created again from an HTTP client builder the listener customized");
            model = null;
            recreated = null;

            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void aRetainedModelIsCreatedAgainWhenTheNextGenerationAddsAChatModelListener() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            // nothing listens on this port: a call fails once the listeners have seen the request
            harness.property("langchain4j.ollama.base-url", "http://localhost:1");
            harness.property("langchain4j.ollama.model-name", "test");
            harness.property("test.http-client", "jdk");
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            ChatModel model = harness.context().getBean(ChatModel.class);

            harness.source("example.Greeter", GREETER.formatted("second"));
            harness.reload();
            assertSame(model, harness.context().getBean(ChatModel.class), "without a listener of the application the model is retained");

            // the configuration injects the chat model listeners, the first of which the next generation adds
            harness.source("example.RequestCounter", CHAT_MODEL_LISTENER);
            harness.reload();
            assertEquals(3, harness.generation());
            ChatModel recreated = harness.context().getBean(ChatModel.class);
            assertNotSame(model, recreated, "the retained model never received the new chat model listener");
            assertThrows(RuntimeException.class, () -> recreated.chat("Say hello"));
            assertEquals(1, counted(harness.context(), "example.RequestCounter", "REQUESTS"), "the new listener sees the next call");
            model = null;

            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void aNamedModelIsCreatedAgainWhenTheNextGenerationAddsAChatModelListenerBesideOneOfItsName() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            // nothing listens on this port: a call fails once the listeners have seen the request
            harness.property("langchain4j.ollama.base-url", "http://localhost:1");
            harness.property("langchain4j.ollama.model-name", "test");
            harness.property("langchain4j.ollama.chat-models.other.model-name", "test");
            harness.property("test.http-client", "jdk");
            harness.property("test.chat-model-listeners", "true");
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.start();
            ChatModel model = harness.context().getBean(ChatModel.class, Qualifiers.byName("other"));

            harness.source("example.Greeter", GREETER.formatted("second"));
            harness.reload();
            assertSame(model, harness.context().getBean(ChatModel.class, Qualifiers.byName("other")),
                "the listeners of a library leave the model retained");

            // the configuration of the model injects every chat model listener, not only the one of its name
            harness.source("example.RequestCounter", CHAT_MODEL_LISTENER);
            harness.reload();
            ChatModel recreated = harness.context().getBean(ChatModel.class, Qualifiers.byName("other"));
            assertNotSame(model, recreated, "the retained model never received the new chat model listener");
            int before = ChatModelListeners.OfTheName.REQUESTS.get();
            assertThrows(RuntimeException.class, () -> recreated.chat("Say hello"));
            assertEquals(before + 1, ChatModelListeners.OfTheName.REQUESTS.get(), "the listener of its name sees the next call");
            assertEquals(1, counted(harness.context(), "example.RequestCounter", "REQUESTS"), "the new listener sees the next call");
            model = null;

            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void aStringOfTheApplicationLeavesRetainedTheModelsItsConfigurationValuesAreBoundFor() {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("langchain4j.ollama.base-url", "http://localhost:11434");
            harness.property("langchain4j.ollama.model-name", "test");
            harness.property("test.http-client", "jdk");
            harness.source("example.Greeter", GREETER.formatted("first"));
            harness.source("example.Strings", STRING_FACTORY);
            harness.start();
            ChatModel model = harness.context().getBean(ChatModel.class);

            // the base URL and the model name are bound from the configuration, not resolved as beans
            harness.source("example.Greeter", GREETER.formatted("second"));
            harness.reload();
            assertSame(model, harness.context().getBean(ChatModel.class), "the model is retained");
            harness.source("example.Greeter", GREETER.formatted("third"));
            harness.reload();
            assertSame(model, harness.context().getBean(ChatModel.class), "the model is retained again");
            model = null;

            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    private static Map<String, String> ollama() {
        Map<String, String> configuration = new LinkedHashMap<>();
        configuration.put("langchain4j.ollama.base-url", ollamaBaseUrl());
        configuration.put("langchain4j.ollama.model-name", OllamaUtils.CHAT_MODEL_NAME);
        configuration.put("langchain4j.ollama.timeout", "120s");
        configuration.put("langchain4j.ollama.chat-model.num-predict", "8");
        return configuration;
    }

    private static String properties(Map<String, String> configuration) {
        StringBuilder properties = new StringBuilder();
        configuration.forEach((key, value) -> properties.append(key).append('=').append(value).append('\n'));
        return properties.toString();
    }

    private static void assertAnswers(ChatModel model) {
        String answer = model.chat("Say hello");
        assertFalse(answer == null || answer.isBlank(), "the model answers");
    }

    private static String store(String... texts) {
        InMemoryEmbeddingStore<TextSegment> store = new InMemoryEmbeddingStore<>();
        for (String text : texts) {
            store.add(Embedding.from(new float[] {1, 0}), TextSegment.from(text));
        }
        return store.serializeToJson();
    }

    @SuppressWarnings("unchecked")
    private static EmbeddingStore<TextSegment> docs(ApplicationContext context) {
        return context.getBean(EmbeddingStore.class, Qualifiers.byName("docs"));
    }

    private static int customized(ApplicationContext context) {
        return counted(context, "example.BuilderListener", "CUSTOMIZED");
    }

    private static int counted(ApplicationContext context, String className, String counter) {
        try {
            return ((AtomicInteger) type(context, className).getField(counter).get(null)).get();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Cannot read the listener", e);
        }
    }

    private static int matches(EmbeddingStore<?> store) {
        return store.search(EmbeddingSearchRequest.builder()
            .queryEmbedding(Embedding.from(new float[] {1, 0}))
            .maxResults(10)
            .build()).matches().size();
    }

    /**
     * Tells the running generation that a reload applied in place retired a class loader, as the development runtime
     * does when it loads changed classes into a new one. The context is not kept: a reference to it would keep the
     * generation reachable.
     */
    private static void retireLoaderInPlace(ReloadHarness harness) {
        ApplicationContext context = harness.context();
        try (URLClassLoader retired = new URLClassLoader(new URL[0], null)) {
            context.publishEvent(new ClassChangeEvent(LangChain4jReloadTest.class, Set.of(retired), context.getClassLoader(),
                List.of(new ClassChange("example.Answers", ClassChange.Kind.MODIFIED)), ReloadStrategy.RELOAD));
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    /**
     * Replaces the definition of a tool in place, as the development runtime does when a reload swaps the definitions
     * of changed classes: the bean is created again, as the new definition would create it, and the watches are told.
     */
    private static void replaceToolInPlace(ApplicationContext context, String className) {
        assertTrue(((WatchableBeanContext) context).recreate(context.getBean(type(context, className))), "the tool is created again");
        replaceDefinitionInPlace(context, className);
    }

    /**
     * Tells the watches that the definition of a bean was replaced in place, as the development runtime does after it
     * swaps the definitions of a reload.
     */
    static void replaceDefinitionInPlace(ApplicationContext context, String className) {
        var definition = context.getBeanDefinition(type(context, className));
        ((BeanWatchNotifier) context).notifyDefinitionChange(List.of(definition), List.of(definition));
    }

    private static String chat(ApplicationContext context, String message) {
        Object assistant = context.getBean(type(context, "example.Assistant"));
        try {
            return (String) type(context, "example.Assistant").getMethod("chat", String.class).invoke(assistant, message);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Cannot call the assistant", e);
        }
    }

    private static Class<?> type(ApplicationContext context, String className) {
        try {
            return Class.forName(className, true, context.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new AssertionError(className + " is not in the application", e);
        }
    }
}
