package example.micronaut.observability

import dev.langchain4j.model.chat.listener.{ChatModelListener, ChatModelResponseContext}
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory

@Singleton // <1>
class TokenUsageListener extends ChatModelListener:

  private val log = LoggerFactory.getLogger(classOf[TokenUsageListener])

  override def onResponse(responseContext: ChatModelResponseContext): Unit = // <2>
    log.info("Tokens used: {}", responseContext.chatResponse().tokenUsage())
