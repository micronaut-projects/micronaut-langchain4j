package example.micronaut.agentic

import dev.langchain4j.data.message.{AiMessage, SystemMessage, UserMessage}
import dev.langchain4j.model.chat.ChatModel
import dev.langchain4j.model.chat.request.ChatRequest
import dev.langchain4j.model.chat.response.ChatResponse
import io.micronaut.context.annotation.{Primary, Property, Requires}
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

import scala.jdk.CollectionConverters.*

@Property(name = "langchain4j.ollama.enabled", value = "false")
@MicronautTest(startApplication = false, environments = Array("supervisor-test"))
class TravelSupervisorAgentTest:

  @Test
  def supervisorInvokesTheSubAgents(supervisor: TravelSupervisorAgent): Unit =
    assertEquals("Visit Italy and cook a pizza", supervisor.organize("I love jazz, plan my holidays"))

/**
 * Plays the planner of the supervisor: recommends a country, then a recipe, then answers.
 */
@Singleton
@Primary
@Requires(env = Array("supervisor-test"))
class ScriptedPlannerChatModel extends ChatModel:

  override def doChat(request: ChatRequest): ChatResponse =
    val user = request.messages().getLast.asInstanceOf[UserMessage].singleText()
    val planner = request.messages().asScala.exists {
      case system: SystemMessage => system.text().contains("planner")
      case _ => false
    }
    val text =
      if !planner then
        if user.contains("travel expert") then "Italy" else "Italy - Pizza"
      else if user.contains("'Italy - Pizza'") then
        """{"agentName": "done", "arguments": {"response": "Visit Italy and cook a pizza"}}"""
      else if user.contains("'Italy'") then
        """{"agentName": "suggestRecipe", "arguments": {"country": "Italy"}}"""
      else
        """{"agentName": "recommendCountry", "arguments": {"topic": "jazz"}}"""
    ChatResponse.builder().aiMessage(AiMessage.from(text)).build()
