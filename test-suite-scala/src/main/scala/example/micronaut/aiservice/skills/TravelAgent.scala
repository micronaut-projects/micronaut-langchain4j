package example.micronaut.aiservice.skills

import dev.langchain4j.service.SystemMessage
import io.micronaut.langchain4j.annotation.AiService

@AiService(skills = "travel") // <1>
trait TravelAgent:

  @SystemMessage(Array("You are a travel agent")) // <2>
  def chat(message: String): String
