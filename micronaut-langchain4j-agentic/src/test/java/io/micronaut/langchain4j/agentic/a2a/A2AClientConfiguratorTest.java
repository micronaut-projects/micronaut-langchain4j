package io.micronaut.langchain4j.agentic.a2a;

import com.sun.net.httpserver.HttpServer;
import dev.langchain4j.agentic.a2a.A2AClientConfigurator;
import dev.langchain4j.agentic.a2a.A2AClientContext;
import dev.langchain4j.agentic.declarative.A2AClientAgent;
import dev.langchain4j.agentic.declarative.A2AServerUrlSupplier;
import dev.langchain4j.agentic.declarative.ParallelAgent;
import dev.langchain4j.agentic.declarative.SequenceAgent;
import dev.langchain4j.service.V;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.Property;
import io.micronaut.context.annotation.Requires;
import io.micronaut.langchain4j.agentic.annotation.AgenticService;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The {@link A2AClientConfigurator} beans apply to the A2A agents of their own bean context.
 */
class A2AClientConfiguratorTest {

    private static final String SPEC_NAME = "A2AClientConfiguratorTest";
    private static int port;

    private final List<String> authorizations = new CopyOnWriteArrayList<>();
    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        port = server.getAddress().getPort();
        server.createContext("/", exchange -> {
            authorizations.add(String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void theBeansConfigureTheAgents() {
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "token", "one"))) {
            RemoteAgent agent = context.getBean(RemoteAgent.class);
            assertThrows(RuntimeException.class, () -> agent.ask("Hello"));
        }
        assertAuthorizations("Bearer one");

        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "token", "two"))) {
            RemoteWorkflow agent = context.getBean(RemoteWorkflow.class);
            assertThrows(RuntimeException.class, () -> agent.run("Hello"));
        }
        assertAuthorizations("Bearer two");
    }

    @Test
    void theAgentsOfSeveralContextsAreIsolated() {
        try (var one = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "token", "one"));
             var two = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "token", "two"))) {
            RemoteAgent first = one.getBean(RemoteAgent.class);
            RemoteAgent second = two.getBean(RemoteAgent.class);
            ParallelWorkflow parallel = one.getBean(ParallelWorkflow.class);
            assertThrows(RuntimeException.class, () -> second.ask("Hello"));
            assertAuthorizations("Bearer two");
            assertThrows(RuntimeException.class, () -> first.ask("Hello"));
            assertAuthorizations("Bearer one");
            // the sub-agents run on other threads
            assertThrows(RuntimeException.class, () -> parallel.run("Hello"));
            assertAuthorizations("Bearer one");
            // every agent has been created: the last context to create one must not win
            assertThrows(RuntimeException.class, () -> second.ask("Hello"));
            assertAuthorizations("Bearer two");
        }
    }

    private void assertAuthorizations(String expected) {
        assertFalse(authorizations.isEmpty());
        authorizations.forEach(authorization -> assertEquals(expected, authorization));
        authorizations.clear();
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AgenticService
    public interface RemoteAgent {
        @A2AClientAgent(description = "A remote agent", outputKey = "answer")
        String ask(@V("question") String question);

        @A2AServerUrlSupplier
        static String url() {
            return "http://localhost:" + port;
        }
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AgenticService
    public interface ParallelWorkflow {
        @ParallelAgent(outputKey = "answer", subAgents = RemoteAgent.class)
        String run(@V("question") String question);
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AgenticService
    public interface RemoteWorkflow {
        @SequenceAgent(outputKey = "answer", subAgents = RemoteAgent.class)
        String run(@V("question") String question);
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class TokenConfigurator implements A2AClientConfigurator {
        private final String token;

        TokenConfigurator(@Property(name = "token") String token) {
            this.token = token;
        }

        @Override
        public Map<String, String> agentCardHeaders(A2AClientContext context) {
            return Map.of("Authorization", "Bearer " + token);
        }
    }
}
