import { AiServiceCreationContext, AiServiceCustomizer } from "java:io.micronaut.langchain4j.aiservices";
import { Singleton } from "java:jakarta.inject";
import { Concierge } from "./Concierge";

@Singleton
export class ConciergeCustomizer implements AiServiceCustomizer<Concierge> { // <1>

    customize(creationContext: AiServiceCreationContext<Concierge>): void {
        creationContext.aiServices()
            .systemMessageTransformer(systemMessage => `${systemMessage} Keep your answers short.`); // <2>
    }
}
