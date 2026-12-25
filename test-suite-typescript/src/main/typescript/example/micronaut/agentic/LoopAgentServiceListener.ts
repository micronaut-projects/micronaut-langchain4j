import { AgenticScope } from "java:dev.langchain4j.agentic.scope";
import { LoopAgentService } from "java:dev.langchain4j.agentic.workflow";
import { Requires } from "java:io.micronaut.context.annotation";
import { BeanCreatedEvent, BeanCreatedEventListener } from "java:io.micronaut.context.event";
import { Singleton } from "java:jakarta.inject";

@Singleton
@Requires({ env: "agentic-docs" })
export class LoopAgentServiceListener implements BeanCreatedEventListener<LoopAgentService<any>> {

    onCreated(event: BeanCreatedEvent<LoopAgentService<any>>): LoopAgentService<any> {
        const builder = event.getBean();
        builder.exitCondition((scope: AgenticScope, iteration: number) => iteration >= 3);
        return builder;
    }
}
