import { Agent } from "java:dev.langchain4j.agentic";
import { UserMessage, V } from "java:dev.langchain4j.service";
import { AgenticService } from "java:io.micronaut.langchain4j.agentic.annotation";
import { provided } from "micronaut";

/**
 * Minimal typed Agentic service used by the test-suite to validate Micronaut integration.
 */
@AgenticService
export abstract class GreeterAgent {

    @UserMessage("Say hello to {{name}}")
    @Agent({ description: "Greets a person by name" })
    greet(@V("name") name: string): string {
        return provided();
    }
}
