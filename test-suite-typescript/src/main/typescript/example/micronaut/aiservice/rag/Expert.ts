import { Result } from "java:dev.langchain4j.service";
import { Requires } from "java:io.micronaut.context.annotation";
import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";

@Requires({ property: "spec.name", value: "RagTest" })
@AiService // <1>
export abstract class Expert {

    ask(question: string): Result<string> { // <2>
        return provided();
    }
}
