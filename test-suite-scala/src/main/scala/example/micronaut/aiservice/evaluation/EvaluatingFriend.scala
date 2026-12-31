package example.micronaut.aiservice.evaluation

import dev.langchain4j.service.{Result, SystemMessage}
import io.micronaut.context.annotation.Requires
import io.micronaut.langchain4j.annotation.AiService

@Requires(property = "spec.name", value = "AiServiceEvaluationExample")
@AiService
trait EvaluatingFriend:

  @SystemMessage(Array("You are a good friend of mine. Answer using slang."))
  def chat(userMessage: String): Result[String]
