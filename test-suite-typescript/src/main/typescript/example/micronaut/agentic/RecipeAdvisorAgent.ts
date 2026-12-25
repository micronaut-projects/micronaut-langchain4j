import { Agent } from "java:dev.langchain4j.agentic";
import { UserMessage, V } from "java:dev.langchain4j.service";
import { AgenticService } from "java:io.micronaut.langchain4j.agentic.annotation";
import { provided } from "micronaut";

@AgenticService({ outputKey: "recipe" })
export abstract class RecipeAdvisorAgent {

    @UserMessage(`
        You are a cooking expert.
        Suggest a popular recipe in {{country}}.
        Reply with the country name and the recipe name separated by a minus sign, then the details.
        `)
    @Agent({ description: "Suggests a popular recipe based on a user request" })
    suggestRecipe(@V("country") country: string): string {
        return provided();
    }
}
