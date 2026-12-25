import { OllamaChatModel } from "java:dev.langchain4j.model.ollama";
import { BeanCreatedEvent, BeanCreatedEventListener } from "java:io.micronaut.context.event";
import { Singleton } from "java:jakarta.inject";

@Singleton
export class OllamaChatModelBuilderListener
    implements BeanCreatedEventListener<OllamaChatModel.OllamaChatModelBuilder> {

    onCreated(event: BeanCreatedEvent<OllamaChatModel.OllamaChatModelBuilder>): OllamaChatModel.OllamaChatModelBuilder {
        const builder = event.getBean();
        builder.temperature(0.0);
        return builder;
    }
}
