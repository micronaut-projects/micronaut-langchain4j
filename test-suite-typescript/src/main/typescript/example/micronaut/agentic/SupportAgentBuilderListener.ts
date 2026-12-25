import { AgentBuilder } from "java:dev.langchain4j.agentic.agent";
import { Requires } from "java:io.micronaut.context.annotation";
import { BeanCreatedEvent, BeanCreatedEventListener } from "java:io.micronaut.context.event";
import { Singleton } from "java:jakarta.inject";

@Singleton
@Requires({ env: "agentic-docs" })
export class SupportAgentBuilderListener implements BeanCreatedEventListener<AgentBuilder<any, any>> {

    onCreated(event: BeanCreatedEvent<AgentBuilder<any, any>>): AgentBuilder<any, any> {
        const builder = event.getBean();
        builder.name("customer-support-agent");
        builder.outputKey("supportResponse");
        return builder;
    }
}
