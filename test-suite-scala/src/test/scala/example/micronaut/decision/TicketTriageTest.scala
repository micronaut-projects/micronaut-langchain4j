package example.micronaut.decision

import dev.langchain4j.model.decision.DecisionModel
import dev.langchain4j.model.decision.request.{ChoiceQuestion, DecisionRequest}
import dev.langchain4j.model.decision.response.{ChoiceAnswer, DecisionResponse, YesNoAnswer}
import io.micronaut.context.annotation.{Property, Requires}
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.{assertEquals, assertFalse}
import org.junit.jupiter.api.Test

import scala.jdk.CollectionConverters.*

@Property(name = "spec.name", value = "TicketTriageTest")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@MicronautTest(startApplication = false)
class TicketTriageTest:

  @Test
  def triagesTickets(triage: TicketTriage): Unit =
    assertFalse(triage.isSpam("I was charged twice"))
    assertEquals(Team.BILLING, triage.route("I was charged twice"))
    assertEquals(0.9, triage.routeWithProbabilities("I was charged twice").probabilityOf(Team.BILLING))

/**
 * Answers no to the yes/no questions and chooses the first option of the other questions.
 */
@Singleton
@Requires(property = "spec.name", value = "TicketTriageTest")
class FirstOptionDecisionModel extends DecisionModel:

  override def doDecide(request: DecisionRequest): DecisionResponse =
    val response = DecisionResponse.builder()
    for (name, question) <- request.questions().asScala do
      question match
        case choice: ChoiceQuestion =>
          val options = choice.options().keySet()
          assertEquals(Team.values.map(_.name).toSet, options.asScala.toSet)
          val first = options.iterator().next()
          val answer = ChoiceAnswer.builder().value(first).options(options)
          options.forEach(option => answer.probability(option, if option == first then 0.9 else 0.1))
          response.answer(name, answer.build())
        case _ =>
          response.answer(name, YesNoAnswer.of(0.1))
    response.build()
