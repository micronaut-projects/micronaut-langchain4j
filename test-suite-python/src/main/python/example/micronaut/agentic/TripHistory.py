from dev.langchain4j.agentic.scope import AgenticScope
from jakarta.inject import Singleton

from .TripPlannerAgent import TripPlannerAgent


@Singleton
class TripHistory:

    def __init__(self, planner: TripPlannerAgent):
        self.planner = planner

    def steps(self, tripId: str) -> list[str]:
        checkpoints = self.planner.getAgenticScope(tripId).checkpoints()  # <1>
        return [checkpoint.agentName() for checkpoint in checkpoints if checkpoint.agentName() is not None]

    def rollbackTo(self, tripId: str, step: str) -> AgenticScope:
        scope = self.planner.getAgenticScope(tripId)
        checkpoint = next(checkpoint for checkpoint in scope.checkpoints() if checkpoint.agentName() == step)
        scope.rollback(checkpoint.id())  # <2>
        return scope
