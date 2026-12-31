package example.micronaut.agentic

import dev.langchain4j.agentic.Agent
import dev.langchain4j.service.{UserMessage, V}
import io.micronaut.langchain4j.agentic.annotation.AgenticService

/**
 * Minimal typed Agentic service used by the test-suite to validate Micronaut integration.
 */
@AgenticService
trait GreeterAgent:

  @UserMessage(Array("Say hello to {{name}}"))
  @Agent(description = "Greets a person by name")
  def greet(@V("name") name: String): String
