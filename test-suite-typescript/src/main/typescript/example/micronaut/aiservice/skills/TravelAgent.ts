import { SystemMessage } from "java:dev.langchain4j.service";
import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";

@AiService({ skills: "travel" }) // <1>
export abstract class TravelAgent {

    @SystemMessage("You are a travel agent") // <2>
    chat(message: string): string {
        return provided();
    }
}
