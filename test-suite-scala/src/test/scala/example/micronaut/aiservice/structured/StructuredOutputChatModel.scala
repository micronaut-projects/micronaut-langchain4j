package example.micronaut.aiservice.structured

import dev.langchain4j.data.message.AiMessage
import dev.langchain4j.model.chat.{Capability, ChatModel}
import dev.langchain4j.model.chat.request.ChatRequest
import dev.langchain4j.model.chat.response.ChatResponse
import io.micronaut.context.annotation.{Primary, Requires}
import jakarta.inject.Singleton

import java.util.Set as JSet

@Singleton
@Primary
@Requires(env = Array("structured-output"))
class StructuredOutputChatModel extends ChatModel:

  private val talk = """{"title": "Structured outputs", "reason": "You like LLMs", "score": 5}"""

  var lastRequest: Option[ChatRequest] = None

  override def doChat(chatRequest: ChatRequest): ChatResponse =
    lastRequest = Some(chatRequest)
    val list = chatRequest.responseFormat().jsonSchema().name().startsWith("List_of_")
    val answer = if list then s"""{"values": [$talk]}""" else talk
    ChatResponse.builder().aiMessage(AiMessage.from(answer)).build()

  override def supportedCapabilities(): JSet[Capability] =
    JSet.of(Capability.RESPONSE_FORMAT_JSON_SCHEMA)
