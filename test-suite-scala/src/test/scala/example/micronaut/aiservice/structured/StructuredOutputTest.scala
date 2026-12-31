package example.micronaut.aiservice.structured

import dev.langchain4j.model.chat.request.json.{JsonArraySchema, JsonObjectSchema}
import example.structured.TalkRecommendation
import io.micronaut.langchain4j.jsonschema.StructuredOutputSchemaProvider
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

import scala.jdk.CollectionConverters.*

@MicronautTest(startApplication = false, environments = Array("structured-output"))
class StructuredOutputTest:

  @Inject
  var talkAdvisor: TalkAdvisor = null

  @Inject
  var chatModel: StructuredOutputChatModel = null

  @Inject
  var schemaProvider: StructuredOutputSchemaProvider = null

  @Test
  def sendsTheGeneratedSchema(): Unit =
    val recommendation = talkAdvisor.recommend("LLMs and Java") // <1>

    assertEquals(TalkRecommendation("Structured outputs", "You like LLMs", 5), recommendation)
    val schema = chatModel.lastRequest.get.responseFormat().jsonSchema() // <2>
    assertEquals("TalkRecommendation", schema.name())
    assertEquals(schemaProvider.findSchema(classOf[TalkRecommendation]).orElseThrow(), schema.rootElement()) // <3>

    val root = schema.rootElement().asInstanceOf[JsonObjectSchema]
    assertEquals("A conference talk recommended to an attendee.", root.description())
    assertEquals(Set("title", "reason", "score"), root.properties().keySet().asScala)
    assertEquals("Why the talk matches the interests of the attendee", root.properties().get("reason").description())

  @Test
  def sendsTheGeneratedSchemaOfListElements(): Unit =
    val shortlist = talkAdvisor.shortlist("LLMs and Java")

    assertEquals(List(TalkRecommendation("Structured outputs", "You like LLMs", 5)), shortlist.asScala.toList)
    val schema = chatModel.lastRequest.get.responseFormat().jsonSchema()
    assertEquals("List_of_TalkRecommendation", schema.name())
    val values = schema.rootElement().asInstanceOf[JsonObjectSchema].properties().get("values").asInstanceOf[JsonArraySchema]
    assertEquals(schemaProvider.findSchema(classOf[TalkRecommendation]).orElseThrow(), values.items())
