import { InputGuardrails } from "java:dev.langchain4j.service.guardrail";
import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";
import { PromptInjectionGuard } from "./PromptInjectionGuard";

@AiService
export abstract class GuardedAssistant {

    @InputGuardrails([PromptInjectionGuard]) // <1>
    chat(userMessage: string): string {
        return provided();
    }
}
