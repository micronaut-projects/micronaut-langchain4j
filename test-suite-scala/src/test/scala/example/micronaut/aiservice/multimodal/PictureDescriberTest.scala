package example.micronaut.aiservice.multimodal

import dev.langchain4j.data.message.{AiMessage, ImageContent, PdfFileContent, TextContent, UserMessage}
import dev.langchain4j.model.chat.ChatModel
import dev.langchain4j.model.chat.request.ChatRequest
import dev.langchain4j.model.chat.response.ChatResponse
import io.micronaut.context.annotation.{Primary, Property, Requires}
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

import java.net.URI
import scala.jdk.CollectionConverters.*

@Property(name = "spec.name", value = "PictureDescriberTest")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@MicronautTest(startApplication = false)
class PictureDescriberTest:

  @Test
  def sendsThePicture(describer: PictureDescriber): Unit =
    assertEquals("text:What is it?|image:https://example.com/cat.png",
      describer.describe("What is it?", "https://example.com/cat.png"))

  @Test
  def sendsTheDocument(describer: PictureDescriber): Unit =
    assertEquals("text:Summarize the risks of this document|pdf:https://example.com/report.pdf",
      describer.summarize("risks", URI.create("https://example.com/report.pdf")))

/**
 * Answers with the contents of the user message.
 */
@Singleton
@Primary
@Requires(property = "spec.name", value = "PictureDescriberTest")
class EchoChatModel extends ChatModel:

  override def doChat(request: ChatRequest): ChatResponse =
    val message = request.messages().getLast.asInstanceOf[UserMessage]
    val described = message.contents().asScala.map {
      case text: TextContent => s"text:${text.text()}"
      case image: ImageContent => s"image:${image.image().url()}"
      case pdf: PdfFileContent => s"pdf:${pdf.pdfFile().url()}"
      case content => content.`type`().name()
    }.mkString("|")
    ChatResponse.builder().aiMessage(AiMessage.from(described)).build()
