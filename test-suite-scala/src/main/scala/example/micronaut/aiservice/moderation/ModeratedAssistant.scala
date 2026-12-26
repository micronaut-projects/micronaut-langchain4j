package example.micronaut.aiservice.moderation

import dev.langchain4j.service.Moderate
import io.micronaut.langchain4j.annotation.AiService

@AiService
trait ModeratedAssistant:

  @Moderate // <1>
  def chat(userMessage: String): String
