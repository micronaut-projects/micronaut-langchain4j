package example.micronaut.aiservice.structured

import dev.langchain4j.service.SystemMessage
import example.structured.TalkRecommendation
import io.micronaut.langchain4j.annotation.AiService

import java.util.List as JList

@AiService
trait TalkAdvisor:

  @SystemMessage(Array("You recommend conference talks to attendees."))
  def recommend(interests: String): TalkRecommendation // <1>

  @SystemMessage(Array("You recommend conference talks to attendees."))
  def shortlist(interests: String): JList[TalkRecommendation] // <2>
