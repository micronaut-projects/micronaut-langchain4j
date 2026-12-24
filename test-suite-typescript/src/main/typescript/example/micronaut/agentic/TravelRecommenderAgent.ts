import { Agent } from "java:dev.langchain4j.agentic";
import { UserMessage, V } from "java:dev.langchain4j.service";
import { AgenticService } from "java:io.micronaut.langchain4j.agentic.annotation";
import { provided } from "micronaut";

@AgenticService({ outputKey: "country" })
export abstract class TravelRecommenderAgent {

    @UserMessage(`
        You are a travel expert and you know a lot about the culture of each country.
        The user is interested in {{topic}}, what's the best country to visit in order to entertain this?
        Your answer MUST be the country name only: no punctuation, no explanations, just the country name.
        `)
    @Agent({ description: "Recommends a country to visit for a given user interest" })
    recommendCountry(@V("topic") topic: string): string {
        return provided();
    }
}
