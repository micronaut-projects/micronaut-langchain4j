package io.micronaut.langchain4j.context;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import io.micronaut.context.annotation.Property;
import io.micronaut.context.annotation.Requires;
import io.micronaut.core.propagation.PropagatedContext;
import io.micronaut.core.propagation.PropagatedContextElement;
import io.micronaut.langchain4j.annotation.AiService;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * The tools that LangChain4j runs on other threads have the propagated context of the caller.
 */
@MicronautTest(startApplication = false)
@Property(name = "spec.name", value = PropagatedContextExecutorProviderTest.SPEC_NAME)
@Property(name = "langchain4j.ai-services.concurrent.execute-tools-concurrently", value = "true")
class PropagatedContextExecutorProviderTest {

    static final String SPEC_NAME = "PropagatedContextExecutorProviderTest";

    @Inject
    ConcurrentAssistant assistant;

    @Inject
    TenantTools tools;

    @Test
    void concurrentToolsHaveThePropagatedContext() {
        PropagatedContext.getOrEmpty().plus(new Tenant("acme")).propagate(() -> assistant.chat("Hello"));

        assertEquals(Map.of("first", "acme", "second", "acme"), tools.tenants);
        assertNotEquals(Map.of("first", Thread.currentThread(), "second", Thread.currentThread()), tools.threads);
    }

    record Tenant(String name) implements PropagatedContextElement {
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AiService(named = "concurrent", tools = TenantTools.class)
    interface ConcurrentAssistant {
        String chat(String message);
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class TenantTools {
        final Map<String, String> tenants = new ConcurrentHashMap<>();
        final Map<String, Thread> threads = new ConcurrentHashMap<>();

        @Tool
        String first() {
            return record("first");
        }

        @Tool
        String second() {
            return record("second");
        }

        private String record(String tool) {
            threads.put(tool, Thread.currentThread());
            tenants.put(tool, PropagatedContext.find().flatMap(context -> context.find(Tenant.class)).map(Tenant::name).orElse("none"));
            return tool;
        }
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class TwoToolsModel implements ChatModel {
        @Override
        public ChatResponse doChat(ChatRequest request) {
            AiMessage message = request.messages().getLast() instanceof ToolExecutionResultMessage
                ? AiMessage.from("done")
                : AiMessage.from(List.of(
                    ToolExecutionRequest.builder().id("1").name("first").arguments("{}").build(),
                    ToolExecutionRequest.builder().id("2").name("second").arguments("{}").build()));
            return ChatResponse.builder().aiMessage(message).build();
        }
    }
}
