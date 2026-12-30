package io.micronaut.langchain4j.ollama;

import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.decision.request.DecisionRequest;
import dev.langchain4j.model.decision.request.YesNoQuestion;
import dev.langchain4j.model.decision.response.YesNoAnswer;
import dev.langchain4j.model.image.ImageModel;
import io.micronaut.context.ApplicationContext;
import io.micronaut.langchain4j.testutils.FakeModelServer;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The models that are only created when they are configured, against a fake endpoint.
 */
class OllamaOptInModelsTest {

    @Test
    void theModelsAreOptIn() {
        try (ApplicationContext context = ApplicationContext.run(Map.of("langchain4j.ollama.base-url", "test"))) {
            assertFalse(context.containsBean(DecisionModel.class));
            assertFalse(context.containsBean(ImageModel.class));
        }
    }

    @Test
    void decides() {
        try (FakeModelServer server = new FakeModelServer("""
                {"model":"nimble","answers":{"q0":{"type":"noul","noul":0.9}}}
                """);
             ApplicationContext context = ApplicationContext.run(Map.of(
                 "langchain4j.ollama.base-url", server.url(),
                 "langchain4j.ollama.decision-model.enabled", "true"))) {
            DecisionRequest request = DecisionRequest.builder()
                .input("I want my money back")
                .question("q0", YesNoQuestion.from("Is this a refund request?"))
                .build();
            YesNoAnswer answer = (YesNoAnswer) context.getBean(DecisionModel.class).decide(request).answers().get("q0");
            assertEquals(0.9, answer.probability());
            String sent = server.requests().getFirst();
            assertTrue(sent.contains("/v1/systemone") && sent.contains("nimble"), sent);
        }
    }

    @Test
    void generatesImages() {
        try (FakeModelServer server = new FakeModelServer("""
                {"model":"test-image","image":"AQID","done":true}
                """);
             ApplicationContext context = ApplicationContext.run(Map.of(
                 "langchain4j.ollama.base-url", server.url(),
                 "langchain4j.ollama.image-model.model-name", "test-image"))) {
            assertEquals("AQID", context.getBean(ImageModel.class).generate("A cat").content().base64Data());
            String sent = server.requests().getFirst();
            assertTrue(sent.contains("/api/generate") && sent.contains("test-image"), sent);
        }
    }
}
