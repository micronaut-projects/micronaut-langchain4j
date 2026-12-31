import { SystemMessage } from "java:dev.langchain4j.service";
import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";

@AiService
export abstract class SupportAssistant {

    @SystemMessage("You answer questions about Micronaut")
    answer(question: string): string {
        return provided();
    }
}
