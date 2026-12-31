package example.micronaut.aiservice.events

import dev.langchain4j.observability.api.event.{AiServiceCompletedEvent, ToolExecutedEvent}
import io.micronaut.runtime.event.annotation.EventListener
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory

@Singleton
class AiServiceAuditor:

  private val log = LoggerFactory.getLogger(classOf[AiServiceAuditor])

  @EventListener // <1>
  def onCompleted(event: AiServiceCompletedEvent): Unit =
    log.info("AI service {} completed invocation {}",
      event.invocationContext().interfaceName(),
      event.invocationContext().invocationId()) // <2>

  @EventListener
  def onToolExecuted(event: ToolExecutedEvent): Unit = // <3>
    log.info("Tool {} returned {}", event.request().name(), event.resultText())
