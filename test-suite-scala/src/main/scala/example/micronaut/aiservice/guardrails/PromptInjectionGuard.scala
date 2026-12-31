package example.micronaut.aiservice.guardrails

import dev.langchain4j.guardrail.{InputGuardrail, InputGuardrailRequest, InputGuardrailResult}
import jakarta.inject.Singleton

import java.util.Locale

@Singleton // <1>
class PromptInjectionGuard extends InputGuardrail:

  override def validate(request: InputGuardrailRequest): InputGuardrailResult = // <2>
    if request.userMessage().singleText().toLowerCase(Locale.ROOT).contains("ignore previous instructions") then
      fatal("Possible prompt injection") // <3>
    else
      success()
