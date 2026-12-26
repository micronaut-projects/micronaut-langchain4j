package example.micronaut

import io.micronaut.langchain4j.testutils.OllamaUtils
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.micronaut.test.support.TestPropertyProvider
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.{Test, TestInstance}
import org.testcontainers.junit.jupiter.Testcontainers

import java.util.Map as JMap

@Testcontainers(disabledWithoutDocker = true)
@MicronautTest(startApplication = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MusicianAssistantTest extends TestPropertyProvider:

  @Test
  def shouldGenerateMusicianTopThreeAlbums(assistant: MusicianAssistant): Unit =
    val musician = assistant.generateTopThreeAlbums("Miles Davis")
    assertTrue(musician.albums.toLowerCase.contains("kind of blue"))

  override def getProperties: JMap[String, String] =
    JMap.of("langchain4j.ollama.base-url", OllamaUtils.ollamaContainerBaseUrl())
