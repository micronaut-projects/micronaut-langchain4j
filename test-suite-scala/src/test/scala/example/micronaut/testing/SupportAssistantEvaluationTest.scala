package example.micronaut.testing

import dev.langchain4j.model.chat.ChatModel
import io.micronaut.context.annotation.{Bean, Factory, Primary, Property, Requires}
import io.micronaut.langchain4j.evaluation.RelevancyEvaluator
import io.micronaut.langchain4j.test.EvaluationAssertions.assertPasses
import io.micronaut.langchain4j.test.{EvaluationSample, EvaluationSamplesSource, ScriptedChatModel}
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.{Inject, Named}
import org.junit.jupiter.params.ParameterizedTest

@Property(name = "spec.name", value = "SupportAssistantEvaluationTest")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@Property(name = "langchain4j.evaluation.chat-model", value = "judge") // <1>
@MicronautTest(startApplication = false)
class SupportAssistantEvaluationTest:

  @Inject
  var assistant: SupportAssistant = null

  @Inject
  var relevancy: RelevancyEvaluator = null // <2>

  @ParameterizedTest
  @EvaluationSamplesSource("samples/support.yml") // <3>
  def answersEachSample(sample: EvaluationSample): Unit =
    val answer = assistant.answer(sample.input())

    assertPasses(sample, relevancy.evaluate(sample.request(answer))) // <4>

@Factory
@Requires(property = "spec.name", value = "SupportAssistantEvaluationTest")
class Models:

  @Bean
  @Primary
  def assistantModel(): ChatModel = // <5>
    ScriptedChatModel.builder()
      .whenUserMessageContains("native").respond("Yes, with GraalVM.")
      .otherwise("Micronaut is a JVM framework for microservices.")
      .build()

  @Bean
  @Named("judge")
  def judge(): ChatModel =
    ScriptedChatModel.respondingWith("PASS\nThe answer is relevant.")
