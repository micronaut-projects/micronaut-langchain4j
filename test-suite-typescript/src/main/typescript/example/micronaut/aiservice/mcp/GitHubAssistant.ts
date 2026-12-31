import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";

@AiService({ mcpClients: ["github"] }) // <1>
export abstract class GitHubAssistant {

    ask(question: string): string {
        return provided();
    }
}
