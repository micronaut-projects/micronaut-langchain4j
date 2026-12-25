import { SystemMessage } from "java:dev.langchain4j.service";
import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";

@AiService
export abstract class Concierge {

    @SystemMessage("You are the concierge of a hotel.")
    ask(question: string): string {
        return provided();
    }
}
