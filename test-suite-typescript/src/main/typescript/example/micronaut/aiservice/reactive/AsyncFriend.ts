import { SystemMessage } from "java:dev.langchain4j.service";
import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";

@AiService
export abstract class AsyncFriend {

    @SystemMessage("You are a good friend of mine. Answer using slang.")
    chat(userMessage: string): Promise<string> { // <1>
        return provided();
    }

    @SystemMessage("You are a good friend of mine. Answer using slang.")
    stream(userMessage: string): AsyncIterable<string> { // <2>
        return provided();
    }
}
