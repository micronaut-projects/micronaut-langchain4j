import { AiServiceCompletedEvent, ToolExecutedEvent } from "java:dev.langchain4j.observability.api.event";
import { EventListener } from "java:io.micronaut.runtime.event.annotation";
import { Singleton } from "java:jakarta.inject";
import { Logger } from "micronaut";

const LOG = new Logger("example.micronaut.aiservice.events.AiServiceAuditor");

@Singleton
export class AiServiceAuditor {

    @EventListener // <1>
    onCompleted(event: AiServiceCompletedEvent): void {
        const context = event.invocationContext();
        LOG.info(`AI service ${context.interfaceName()} completed invocation ${context.invocationId()}`); // <2>
    }

    @EventListener
    onToolExecuted(event: ToolExecutedEvent): void { // <3>
        LOG.info(`Tool ${event.request().name()} returned ${event.resultText()}`);
    }
}
