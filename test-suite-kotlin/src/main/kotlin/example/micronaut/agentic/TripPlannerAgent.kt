package example.micronaut.agentic

import dev.langchain4j.agentic.declarative.SequenceAgent
import dev.langchain4j.agentic.scope.AgenticScopeAccess
import dev.langchain4j.service.MemoryId
import dev.langchain4j.service.V
import io.micronaut.langchain4j.agentic.annotation.AgenticService

@AgenticService
interface TripPlannerAgent : AgenticScopeAccess { // <1>

    @SequenceAgent(subAgents = [TravelRecommenderAgent::class, RecipeAdvisorAgent::class], outputKey = "recipe")
    fun plan(@MemoryId tripId: String, @V("topic") topic: String): String // <2>
}
