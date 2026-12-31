package example.micronaut.agentic;

import dev.langchain4j.agentic.declarative.SequenceAgent;
import dev.langchain4j.agentic.scope.AgenticScopeAccess;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.V;
import io.micronaut.langchain4j.agentic.annotation.AgenticService;

@AgenticService
public interface TripPlannerAgent extends AgenticScopeAccess { // <1>

    @SequenceAgent(subAgents = {TravelRecommenderAgent.class, RecipeAdvisorAgent.class}, outputKey = "recipe")
    String plan(@MemoryId String tripId, @V("topic") String topic); // <2>
}
