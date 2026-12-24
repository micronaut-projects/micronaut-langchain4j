package example.micronaut.decision

import dev.langchain4j.service.V
import dev.langchain4j.service.decision.{Choice, Decide}
import io.micronaut.langchain4j.annotation.DecisionService

@DecisionService // <1>
trait TicketTriage:

  @Decide("Is this message spam?")
  def isSpam(@V("message") message: String): Boolean // <2>

  @Decide("Which team should handle this ticket?")
  def route(@V("ticket") ticket: String): Team // <3>

  @Decide("Which team should handle this ticket?")
  def routeWithProbabilities(@V("ticket") ticket: String): Choice[Team] // <4>
