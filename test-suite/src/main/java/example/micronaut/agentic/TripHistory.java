package example.micronaut.agentic;

import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.agentic.scope.AgenticScopeCheckpoint;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class TripHistory {

    private final TripPlannerAgent planner;

    TripHistory(TripPlannerAgent planner) {
        this.planner = planner;
    }

    public List<String> steps(String tripId) {
        return planner.getAgenticScope(tripId).checkpoints().stream() // <1>
            .filter(checkpoint -> checkpoint.agentName() != null)
            .map(AgenticScopeCheckpoint::agentName)
            .toList();
    }

    public AgenticScope rollbackTo(String tripId, String step) {
        AgenticScope scope = planner.getAgenticScope(tripId);
        for (AgenticScopeCheckpoint checkpoint : scope.checkpoints()) {
            if (step.equals(checkpoint.agentName())) {
                scope.rollback(checkpoint.id()); // <2>
                return scope;
            }
        }
        throw new IllegalArgumentException("No step " + step);
    }
}
