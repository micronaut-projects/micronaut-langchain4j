package example.micronaut.aiservice.evaluation

import dev.langchain4j.model.chat.ChatModel
import io.micronaut.context.annotation.Property
import io.micronaut.langchain4j.evaluation.{EvaluationRequest, RelevancyEvaluator}
import io.micronaut.langchain4j.testutils.OllamaTestPropertyProvider
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertFalse, assertNotNull}
import org.junit.jupiter.api.{Test, TestInstance}
import org.testcontainers.junit.jupiter.Testcontainers

@Property(name = "spec.name", value = "AiServiceEvaluationExample")
@Testcontainers(disabledWithoutDocker = true)
@MicronautTest(startApplication = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AiServiceEvaluationExample extends OllamaTestPropertyProvider:

  @Test
  def evaluatesAiServiceResponse(friend: EvaluatingFriend, chatModel: ChatModel): Unit =
    val userText = "Reply with exactly: Micronaut is a JVM framework."
    val response = friend.chat(userText)

    val evaluator = RelevancyEvaluator(chatModel)
    val evaluation = evaluator.evaluate(EvaluationRequest.from(userText, response))

    assertNotNull(evaluation)
    assertFalse(evaluation.feedback().isBlank)
