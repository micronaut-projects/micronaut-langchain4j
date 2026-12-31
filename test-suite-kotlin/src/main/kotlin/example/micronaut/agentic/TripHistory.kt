package example.micronaut.agentic

import dev.langchain4j.agentic.scope.AgenticScope
import jakarta.inject.Singleton

@Singleton
class TripHistory(private val planner: TripPlannerAgent) {

    fun steps(tripId: String): List<String> =
        planner.getAgenticScope(tripId).checkpoints().mapNotNull { it.agentName() } // <1>

    fun rollbackTo(tripId: String, step: String): AgenticScope {
        val scope = planner.getAgenticScope(tripId)
        val checkpoint = scope.checkpoints().first { it.agentName() == step }
        scope.rollback(checkpoint.id()) // <2>
        return scope
    }
}
