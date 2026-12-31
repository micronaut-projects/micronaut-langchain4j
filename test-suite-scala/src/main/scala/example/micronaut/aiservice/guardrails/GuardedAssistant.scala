package example.micronaut.aiservice.guardrails

import dev.langchain4j.service.guardrail.InputGuardrails
import io.micronaut.langchain4j.annotation.AiService

@AiService
trait GuardedAssistant:

  @InputGuardrails(Array(classOf[PromptInjectionGuard])) // <1>
  def chat(userMessage: String): String
