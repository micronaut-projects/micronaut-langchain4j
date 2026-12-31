package example.micronaut.agentic

import dev.langchain4j.agentic.workflow.LoopAgentService
import io.micronaut.context.annotation.Requires
import io.micronaut.context.event.{BeanCreatedEvent, BeanCreatedEventListener}
import jakarta.inject.Singleton

@Singleton
@Requires(env = Array("agentic-docs"))
class LoopAgentServiceListener extends BeanCreatedEventListener[LoopAgentService[?]]:

  override def onCreated(event: BeanCreatedEvent[LoopAgentService[?]]): LoopAgentService[?] =
    val builder = event.getBean
    builder.exitCondition((scope, iteration) => iteration >= 3)
    builder
