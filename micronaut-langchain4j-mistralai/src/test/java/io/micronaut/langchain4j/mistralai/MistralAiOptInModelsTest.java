package io.micronaut.langchain4j.mistralai;

import dev.langchain4j.model.moderation.ModerationModel;
import io.micronaut.context.ApplicationContext;
import io.micronaut.langchain4j.testutils.FakeModelServer;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The models that are only created when they are configured, against a fake endpoint.
 */
class MistralAiOptInModelsTest {

    @Test
    void theModelsAreOptIn() {
        try (ApplicationContext context = ApplicationContext.run(Map.of("langchain4j.mistral-ai.api-key", "test"))) {
            assertFalse(context.containsBean(ModerationModel.class));
        }
    }

    @Test
    void moderates() {
        try (FakeModelServer server = new FakeModelServer("""
                {"id":"1","model":"test","results":[{"categories":{"violence_and_threats":true},"category_scores":{"violence_and_threats":0.9}}]}
                """);
             ApplicationContext context = ApplicationContext.run(Map.of(
                 "langchain4j.mistral-ai.api-key", "test",
                 "langchain4j.mistral-ai.moderation-model.base-url", server.url()))) {
            assertTrue(context.getBean(ModerationModel.class).moderate("I will hurt you").content().flagged());
            String sent = server.requests().getFirst();
            assertTrue(sent.contains("/moderations") && sent.contains("mistral-moderation-latest"), sent);
        }
    }
}
