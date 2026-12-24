import { InputGuardrail, InputGuardrailRequest, InputGuardrailResult } from "java:dev.langchain4j.guardrail";
import { Singleton } from "java:jakarta.inject";

export interface PromptInjectionGuard extends Pick<InputGuardrail, "fatal" | "success"> {
}

@Singleton // <1>
export class PromptInjectionGuard implements InputGuardrail.Required {

    validate(request: InputGuardrailRequest): InputGuardrailResult { // <2>
        if (request.userMessage().singleText().toLowerCase().includes("ignore previous instructions")) {
            return this.fatal("Possible prompt injection"); // <3>
        }
        return this.success();
    }
}
