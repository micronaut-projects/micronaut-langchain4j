package example.micronaut.agentic

import dev.langchain4j.agentic.scope.AgenticScope
import groovy.transform.CompileStatic
import jakarta.inject.Singleton

@Singleton
@CompileStatic
class TripHistory {

    private final TripPlannerAgent planner

    TripHistory(TripPlannerAgent planner) {
        this.planner = planner
    }

    List<String> steps(String tripId) {
        planner.getAgenticScope(tripId).checkpoints() // <1>
            .collect { it.agentName() }
            .findAll { it != null }
    }

    AgenticScope rollbackTo(String tripId, String step) {
        AgenticScope scope = planner.getAgenticScope(tripId)
        def checkpoint = scope.checkpoints().find { it.agentName() == step }
        if (checkpoint == null) {
            throw new IllegalArgumentException("No step " + step)
        }
        scope.rollback(checkpoint.id()) // <2>
        return scope
    }
}
