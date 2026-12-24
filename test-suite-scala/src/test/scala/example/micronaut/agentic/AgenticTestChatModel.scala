package example.micronaut.agentic

import dev.langchain4j.data.message.AiMessage
import dev.langchain4j.model.chat.ChatModel
import dev.langchain4j.model.chat.request.ChatRequest
import dev.langchain4j.model.chat.response.ChatResponse
import io.micronaut.context.annotation.{Primary, Requires}
import jakarta.inject.Singleton

import java.util.concurrent.atomic.AtomicInteger

@Singleton
@Primary
@Requires(env = Array("agentic-test"))
class AgenticTestChatModel extends ChatModel:

  val calls = AtomicInteger()

  override def doChat(request: ChatRequest): ChatResponse =
    calls.incrementAndGet()
    ChatResponse.builder()
      .aiMessage(AiMessage.from("agentic test response"))
      .build()
