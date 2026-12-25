import { SystemMessage } from "java:dev.langchain4j.service";
import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";

@AiService // <1>
export abstract class Friend {

    @SystemMessage("You are a good friend of mine. Answer using slang.") // <2>
    chat(userMessage: string): string {
        return provided();
    }
}
