package example.micronaut.agentic

import dev.langchain4j.agentic.agent.AgentBuilder
import io.micronaut.context.annotation.Requires
import io.micronaut.context.event.{BeanCreatedEvent, BeanCreatedEventListener}
import jakarta.inject.Singleton

@Singleton
@Requires(env = Array("agentic-docs"))
class SupportAgentBuilderListener extends BeanCreatedEventListener[AgentBuilder[?, ?]]:

  override def onCreated(event: BeanCreatedEvent[AgentBuilder[?, ?]]): AgentBuilder[?, ?] =
    val builder = event.getBean
    builder.name("customer-support-agent")
    builder.outputKey("supportResponse")
    builder
