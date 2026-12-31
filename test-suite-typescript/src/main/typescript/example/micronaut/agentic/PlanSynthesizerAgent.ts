import { Agent } from "java:dev.langchain4j.agentic";
import { UserMessage, V } from "java:dev.langchain4j.service";
import { AgenticService } from "java:io.micronaut.langchain4j.agentic.annotation";
import { provided } from "micronaut";

@AgenticService({ outputKey: "plan" })
export abstract class PlanSynthesizerAgent {

    @UserMessage(`
        You are a helpful planner.
        Create a concise plan for an enjoyable evening in {{country}} that features the recipe "{{recipe}}".
        Respond with a single sentence plan with concrete, practical steps.
        `)
    @Agent({ description: "Synthesizes a final evening plan from intermediate agent outputs" })
    synthesize(@V("country") country: string, @V("recipe") recipe: string): string {
        return provided();
    }
}
