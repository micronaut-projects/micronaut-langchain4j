package example.micronaut.aiservice.customizer

import io.micronaut.langchain4j.aiservices.{AiServiceCreationContext, AiServiceCustomizer}
import jakarta.inject.Singleton

import java.util.function.UnaryOperator

@Singleton
class ConciergeCustomizer extends AiServiceCustomizer[Concierge]: // <1>

  override def customize(creationContext: AiServiceCreationContext[Concierge]): Unit =
    val transformer: UnaryOperator[String] = systemMessage => s"$systemMessage Keep your answers short."
    creationContext.aiServices().systemMessageTransformer(transformer) // <2>
