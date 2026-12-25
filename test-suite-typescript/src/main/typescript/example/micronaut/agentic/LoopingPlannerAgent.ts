import { Agent } from "java:dev.langchain4j.agentic";
import { LoopAgent } from "java:dev.langchain4j.agentic.declarative";
import { AgenticScope } from "java:dev.langchain4j.agentic.scope";
import { LoopAgentService } from "java:dev.langchain4j.agentic.workflow";
import { UserMessage, V } from "java:dev.langchain4j.service";
import { Requires } from "java:io.micronaut.context.annotation";
import { BeanCreatedEvent, BeanCreatedEventListener } from "java:io.micronaut.context.event";
import { AllowsReflection } from "java:io.micronaut.core.annotation";
import { AgenticService } from "java:io.micronaut.langchain4j.agentic.annotation";
import { Singleton } from "java:jakarta.inject";
import { provided } from "micronaut";

@AllowsReflection
export abstract class TranslatorAgent {

    @UserMessage(`
        You are a translator.
        If the text is in English, translate to French.
        If the text is in French, translate to German.
        If the text is in German, translate to Spanish.
        Translate this: "{{text}}". Answer with the translation only, no explanations, no details.
        `)
    @Agent({ outputKey: "text" })
    translate(@V("text") text: string): string {
        return provided();
    }
}

/**
 * Demonstrates declarative LoopAgent orchestration using Micronaut DI.
 */
@AgenticService({ outputKey: "translation" })
export abstract class LoopingPlannerAgent {

    @LoopAgent({
        subAgents: [
            TranslatorAgent
        ],
        outputKey: "text",
        maxIterations: 3
    })
    translatesInLoop(@V("text") text: string): string {
        return provided();
    }
}

@Singleton
@Requires({ property: "spec.name", value: "LoopingPlannerAgentTest" })
export class LoopBuilderListener implements BeanCreatedEventListener<LoopAgentService<any>> {

    onCreated(event: BeanCreatedEvent<LoopAgentService<any>>): LoopAgentService<any> {
        const builder = event.getBean();
        builder.exitCondition((scope: AgenticScope, iteration: number) => iteration === 3);
        return builder;
    }
}
