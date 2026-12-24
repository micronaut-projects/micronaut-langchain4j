import { Moderate } from "java:dev.langchain4j.service";
import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";

@AiService
export abstract class ModeratedAssistant {

    @Moderate // <1>
    chat(userMessage: string): string {
        return provided();
    }
}
