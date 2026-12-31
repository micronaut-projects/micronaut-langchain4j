package example.micronaut.aiservice.customizer

import dev.langchain4j.service.SystemMessage
import io.micronaut.langchain4j.annotation.AiService

@AiService
trait Concierge:

  @SystemMessage(Array("You are the concierge of a hotel."))
  def ask(question: String): String
