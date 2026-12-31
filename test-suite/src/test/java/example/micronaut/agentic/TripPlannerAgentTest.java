package example.micronaut.agentic;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import io.micronaut.context.annotation.Primary;
import io.micronaut.context.annotation.Property;
import io.micronaut.context.annotation.Requires;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@Property(name = "langchain4j.ollama.enabled", value = "false")
@Property(name = "spec.name", value = "TripPlannerAgentTest")
@MicronautTest(startApplication = false)
class TripPlannerAgentTest {

    @Test
    void theTripIsRolledBackToAStep(TripPlannerAgent planner, TripHistory history) {
        assertEquals("Pizza", planner.plan("trip-1", "jazz"));
        assertEquals(List.of("suggestRecipe", "recommendCountry"), history.steps("trip-1"));

        var scope = history.rollbackTo("trip-1", "recommendCountry");
        assertEquals("Italy", scope.readState("country"));
        assertFalse(scope.hasState("recipe"));
    }

    @Singleton
    @Primary
    @Requires(property = "spec.name", value = "TripPlannerAgentTest")
    static class TravelModel implements ChatModel {

        @Override
        public ChatResponse doChat(ChatRequest request) {
            String user = ((UserMessage) request.messages().getLast()).singleText();
            return ChatResponse.builder().aiMessage(AiMessage.from(user.contains("travel expert") ? "Italy" : "Pizza")).build();
        }
    }
}
