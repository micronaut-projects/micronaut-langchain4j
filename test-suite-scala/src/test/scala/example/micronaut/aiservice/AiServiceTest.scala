package example.micronaut.aiservice

import dev.langchain4j.model.chat.ChatModel
import io.micronaut.langchain4j.testutils.OllamaTestPropertyProvider
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.{Test, TestInstance}
import org.testcontainers.junit.jupiter.Testcontainers

@Testcontainers(disabledWithoutDocker = true)
@MicronautTest(startApplication = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AiServiceTest extends OllamaTestPropertyProvider:

  @Test
  def testAiService(friend: Friend, languageModel: ChatModel): Unit =
    val result = friend.chat("Hello")

    assertNotNull(result)
    assertNotNull(languageModel)
