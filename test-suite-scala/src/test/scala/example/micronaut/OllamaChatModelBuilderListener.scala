package example.micronaut

import dev.langchain4j.model.ollama.OllamaChatModel
import io.micronaut.context.event.{BeanCreatedEvent, BeanCreatedEventListener}
import jakarta.inject.Singleton

@Singleton
class OllamaChatModelBuilderListener extends BeanCreatedEventListener[OllamaChatModel.OllamaChatModelBuilder]:

  override def onCreated(
    event: BeanCreatedEvent[OllamaChatModel.OllamaChatModelBuilder]
  ): OllamaChatModel.OllamaChatModelBuilder =
    val builder = event.getBean
    builder.temperature(0.0)
    builder
