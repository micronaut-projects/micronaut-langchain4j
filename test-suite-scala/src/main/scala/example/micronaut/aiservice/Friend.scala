package example.micronaut.aiservice

import dev.langchain4j.service.SystemMessage
import io.micronaut.langchain4j.annotation.AiService

@AiService // <1>
trait Friend:

  @SystemMessage(Array("You are a good friend of mine. Answer using slang.")) // <2>
  def chat(userMessage: String): String
