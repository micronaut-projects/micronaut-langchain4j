import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";

@AiService({ toolProviders: ["weather"] }) // <1>
export abstract class WeatherAssistant {

    ask(question: string): string {
        return provided();
    }
}
