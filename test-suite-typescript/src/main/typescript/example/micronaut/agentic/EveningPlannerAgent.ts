import { SequenceAgent } from "java:dev.langchain4j.agentic.declarative";
import { V } from "java:dev.langchain4j.service";
import { AgenticService } from "java:io.micronaut.langchain4j.agentic.annotation";
import { provided } from "micronaut";
import { PlanSynthesizerAgent } from "./PlanSynthesizerAgent";
import { RecipeAdvisorAgent } from "./RecipeAdvisorAgent";
import { TravelRecommenderAgent } from "./TravelRecommenderAgent";

/**
 * Declarative sequence workflow inspired by the "EveningPlannerAgent" example.
 * This agent coordinates sub-agents and produces a final "plan" output.
 */
@AgenticService({ outputKey: "plan" })
export abstract class EveningPlannerAgent {

    // Declarative sequence workflow definition (Micronaut provides the method body)
    @SequenceAgent({
        subAgents: [
            TravelRecommenderAgent,
            RecipeAdvisorAgent,
            PlanSynthesizerAgent
        ],
        outputKey: "plan",
        name: "planEvening"
    })
    plan(@V("topic") topic: string): string {
        return provided();
    }
}
