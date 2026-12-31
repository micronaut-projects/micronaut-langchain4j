package example.micronaut.agentic

import dev.langchain4j.agentic.declarative.SupervisorAgent
import dev.langchain4j.agentic.supervisor.SupervisorResponseStrategy
import dev.langchain4j.service.V
import io.micronaut.langchain4j.agentic.annotation.AgenticService

/**
 * A supervisor agent: the chat model plans which sub-agent to invoke next until the request is addressed.
 */
@AgenticService
trait TravelSupervisorAgent:

  @SupervisorAgent(
    subAgents = Array(
      classOf[TravelRecommenderAgent],
      classOf[RecipeAdvisorAgent]
    ),
    responseStrategy = SupervisorResponseStrategy.SUMMARY,
    maxAgentsInvocations = 5
  )
  def organize(@V("request") request: String): String
