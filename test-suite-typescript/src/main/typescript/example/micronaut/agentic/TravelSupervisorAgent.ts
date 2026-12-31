import { SupervisorAgent } from "java:dev.langchain4j.agentic.declarative";
import { SupervisorResponseStrategy } from "java:dev.langchain4j.agentic.supervisor";
import { V } from "java:dev.langchain4j.service";
import { AgenticService } from "java:io.micronaut.langchain4j.agentic.annotation";
import { provided } from "micronaut";
import { RecipeAdvisorAgent } from "./RecipeAdvisorAgent";
import { TravelRecommenderAgent } from "./TravelRecommenderAgent";

/**
 * A supervisor agent: the chat model plans which sub-agent to invoke next until the request is addressed.
 */
@AgenticService
export abstract class TravelSupervisorAgent {

    @SupervisorAgent({
        subAgents: [
            TravelRecommenderAgent,
            RecipeAdvisorAgent
        ],
        responseStrategy: SupervisorResponseStrategy.SUMMARY,
        maxAgentsInvocations: 5
    })
    organize(@V("request") request: string): string {
        return provided();
    }
}
