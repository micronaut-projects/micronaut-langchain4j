package io.micronaut.langchain4j.elasticsearch;

import com.sun.net.httpserver.HttpServer;
import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.decision.request.DecisionRequest;
import dev.langchain4j.model.decision.request.YesNoQuestion;
import dev.langchain4j.model.decision.response.YesNoAnswer;
import io.micronaut.context.ApplicationContext;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The decision model sends its requests with the Elasticsearch client bean.
 */
class ElasticDecisionModelTest {

    private static final String RESPONSE = """
        {"decision":{"answers":{"refund":{"type":"predicate","probability":0.9}}}}
        """;

    @Test
    void theModelIsOptIn() {
        try (ApplicationContext context = ApplicationContext.run(Map.of("elasticsearch.httpHosts", "http://localhost:1"))) {
            assertFalse(context.containsBean(DecisionModel.class));
        }
    }

    @Test
    void decides() throws Exception {
        List<String> requests = new CopyOnWriteArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            requests.add(exchange.getRequestURI().getPath() + " "
                + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = RESPONSE.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.getResponseHeaders().add("X-Elastic-Product", "Elasticsearch");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try (ApplicationContext context = ApplicationContext.run(Map.of(
            "elasticsearch.httpHosts", "http://localhost:" + server.getAddress().getPort(),
            "langchain4j.elasticsearch.decision-model.inference-id", "my-decisions"))) {
            DecisionRequest request = DecisionRequest.builder()
                .input("I want my money back")
                .question("refund", YesNoQuestion.from("Is this a refund request?"))
                .build();
            YesNoAnswer answer = (YesNoAnswer) context.getBean(DecisionModel.class).decide(request).answers().get("refund");
            assertEquals(0.9, answer.probability());
            assertTrue(requests.getFirst().startsWith("/_inference/decision/my-decisions "), requests::toString);
        } finally {
            server.stop(0);
        }
    }
}
