package example.micronaut.agentic

import dev.langchain4j.data.message.AiMessage
import dev.langchain4j.data.message.UserMessage
import dev.langchain4j.model.chat.ChatModel
import dev.langchain4j.model.chat.request.ChatRequest
import dev.langchain4j.model.chat.response.ChatResponse
import io.micronaut.context.annotation.Primary
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

@Property(name = "langchain4j.ollama.enabled", value = "false")
@Property(name = "spec.name", value = "TripPlannerAgentTest")
@MicronautTest(startApplication = false)
internal class TripPlannerAgentTest {

    @Test
    fun theTripIsRolledBackToAStep(planner: TripPlannerAgent, history: TripHistory) {
        assertEquals("Pizza", planner.plan("trip-1", "jazz"))
        assertEquals(listOf("suggestRecipe", "recommendCountry"), history.steps("trip-1"))

        val scope = history.rollbackTo("trip-1", "recommendCountry")
        assertEquals("Italy", scope.readState("country"))
        assertFalse(scope.hasState("recipe"))
    }

    @Singleton
    @Primary
    @Requires(property = "spec.name", value = "TripPlannerAgentTest")
    class TravelModel : ChatModel {

        override fun doChat(request: ChatRequest): ChatResponse {
            val user = (request.messages().last() as UserMessage).singleText()
            return ChatResponse.builder().aiMessage(AiMessage.from(if (user.contains("travel expert")) "Italy" else "Pizza")).build()
        }
    }
}
