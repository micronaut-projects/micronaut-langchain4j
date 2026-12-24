package example.structured

import com.fasterxml.jackson.annotation.JsonPropertyDescription
import io.micronaut.jsonschema.JsonSchema
import io.micronaut.serde.annotation.Serdeable

/**
 * A conference talk recommended to an attendee.
 */
@JsonSchema // <1>
@Serdeable
case class TalkRecommendation(
  @JsonPropertyDescription("The title of the talk")
  title: String,
  @JsonPropertyDescription("Why the talk matches the interests of the attendee")
  reason: String,
  @JsonPropertyDescription("How well the talk matches the interests, from 1 to 5")
  score: Int
)
