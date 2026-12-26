package example.micronaut.aiservice.multimodal

import dev.langchain4j.service.{SystemMessage, UserMessage, V}
import io.micronaut.langchain4j.annotation.{AiService, ImageUrl, PdfUrl}

import java.net.URI

@AiService
trait PictureDescriber:

  @SystemMessage(Array("You describe pictures for visually impaired people"))
  def describe(
    @UserMessage question: String,
    @UserMessage @ImageUrl picture: String // <1>
  ): String

  @UserMessage(Array("Summarize the {{topic}} of this document"))
  def summarize(
    @V("topic") topic: String,
    @UserMessage @PdfUrl document: URI // <2>
  ): String
