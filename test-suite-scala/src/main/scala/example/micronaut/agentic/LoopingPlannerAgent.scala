package example.micronaut.agentic

import dev.langchain4j.agentic.Agent
import dev.langchain4j.agentic.declarative.LoopAgent
import dev.langchain4j.agentic.workflow.LoopAgentService
import dev.langchain4j.service.{UserMessage, V}
import io.micronaut.context.annotation.Requires
import io.micronaut.context.event.{BeanCreatedEvent, BeanCreatedEventListener}
import io.micronaut.langchain4j.agentic.annotation.AgenticService
import jakarta.inject.Singleton

/**
 * Demonstrates declarative LoopAgent orchestration using Micronaut DI.
 */
@AgenticService(outputKey = "translation")
trait LoopingPlannerAgent:

  @LoopAgent(
    subAgents = Array(classOf[LoopingPlannerAgent.TranslatorAgent]),
    outputKey = "text",
    maxIterations = 4
  )
  def translatesInLoop(@V("text") text: String): String

object LoopingPlannerAgent:

  trait TranslatorAgent:

    @UserMessage(Array("""
      You are a translator.
      If the text is in English, translate to French.
      If the text is in French, translate to German.
      If the text is in German, translate to Spanish.
      Translate this: "{{text}}". Answer with the translation only, no explanations, no details.
      """))
    @Agent(outputKey = "text")
    def translate(@V("text") text: String): String

  @Singleton
  @Requires(property = "spec.name", value = "LoopingPlannerAgentTest")
  class LoopBuilderListener extends BeanCreatedEventListener[LoopAgentService[?]]:

    override def onCreated(event: BeanCreatedEvent[LoopAgentService[?]]): LoopAgentService[?] =
      val builder = event.getBean
      // Before the limit of iterations is reached
      builder.exitCondition((scope, index) => index == 3)
      builder
