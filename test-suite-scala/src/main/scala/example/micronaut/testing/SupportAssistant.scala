package example.micronaut.testing

import dev.langchain4j.service.SystemMessage
import io.micronaut.langchain4j.annotation.AiService

@AiService
trait SupportAssistant:

  @SystemMessage(Array("You answer questions about Micronaut"))
  def answer(question: String): String
