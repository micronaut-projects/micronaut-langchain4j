package example.micronaut.agentic

import dev.langchain4j.agentic.Agent
import dev.langchain4j.service.{UserMessage, V}
import io.micronaut.langchain4j.agentic.annotation.AgenticService

/**
 * Suggests a popular recipe for a given country.
 * Derived agent id: "recipe-advisor".
 */
@AgenticService(outputKey = "recipe")
trait RecipeAdvisorAgent:

  @UserMessage(Array("""
    You are a cooking expert.
    Suggest a popular recipe in {{country}}.
    Reply with the country name and the recipe name separated by a minus sign, then the details.
    """))
  @Agent(description = "Suggests a popular recipe based on a user request")
  def suggestRecipe(@V("country") country: String): String
