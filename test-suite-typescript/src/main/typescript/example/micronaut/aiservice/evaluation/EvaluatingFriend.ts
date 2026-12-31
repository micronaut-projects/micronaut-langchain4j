import { Result, SystemMessage } from "java:dev.langchain4j.service";
import { Requires } from "java:io.micronaut.context.annotation";
import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";

@Requires({ property: "spec.name", value: "AiServiceEvaluationExample" })
@AiService
export abstract class EvaluatingFriend {

    @SystemMessage("You are a good friend of mine. Answer using slang.")
    chat(userMessage: string): Result<string> {
        return provided();
    }
}
