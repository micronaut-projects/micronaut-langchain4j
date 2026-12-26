package example.micronaut.aiservice.tools

import io.micronaut.langchain4j.annotation.AiService

@AiService(toolProviders = Array("weather")) // <1>
trait WeatherAssistant:

  def ask(question: String): String
