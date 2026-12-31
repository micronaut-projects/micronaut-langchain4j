package io.micronaut.langchain4j.googleaigemini;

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
class GoogleAiGeminiOptInModelsTest {

    @Test
    void theModelsAreOptIn() {
        try (ApplicationContext context = ApplicationContext.run(Map.of("langchain4j.google-ai-gemini.api-key", "test"))) {
            assertFalse(context.containsBean(DecisionModel.class));
            assertFalse(context.containsBean(ImageModel.class));
        }
    }

    @Test
    void decides() {
        try (FakeModelServer server = new FakeModelServer("""
                {"answers":{"q0":{"type":"noul","noul":0.9}}}
                """);
             ApplicationContext context = ApplicationContext.run(Map.of(
                 "langchain4j.google-ai-gemini.api-key", "test",
                 "langchain4j.google-ai-gemini.decision-model.base-url", server.url()))) {
            DecisionRequest request = DecisionRequest.builder()
                .input("I want my money back")
                .question("q0", YesNoQuestion.from("Is this a refund request?"))
                .build();
            YesNoAnswer answer = (YesNoAnswer) context.getBean(DecisionModel.class).decide(request).answers().get("q0");
            assertEquals(0.9, answer.probability());
            String sent = server.requests().getFirst();
            assertTrue(sent.contains("decisions") && sent.contains("gemini-decision-1"), sent);
        }
    }

    @Test
    void generatesImages() {
        try (FakeModelServer server = new FakeModelServer("""
                {"candidates":[{"content":{"role":"model","parts":[{"inlineData":{"mimeType":"image/png","data":"AQID"}}]},"finishReason":"STOP"}]}
                """);
             ApplicationContext context = ApplicationContext.run(Map.of(
                 "langchain4j.google-ai-gemini.api-key", "test",
                 "langchain4j.google-ai-gemini.image-model.base-url", server.url()))) {
            assertEquals("AQID", context.getBean(ImageModel.class).generate("A cat").content().base64Data());
            assertTrue(server.requests().getFirst().contains("gemini-2.5-flash-image"), server.requests()::toString);
        }
    }
}
