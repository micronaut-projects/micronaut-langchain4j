from abc import ABC, abstractmethod
from typing import Annotated

from dev.langchain4j.agentic.declarative import SequenceAgent
from dev.langchain4j.agentic.scope import AgenticScopeAccess
from dev.langchain4j.service import MemoryId, V
from micronaut.langchain4j.agentic.annotation import AgenticService

from .RecipeAdvisorAgent import RecipeAdvisorAgent
from .TravelRecommenderAgent import TravelRecommenderAgent


@AgenticService
class TripPlannerAgent(AgenticScopeAccess, ABC):  # <1>

    @SequenceAgent(subAgents=[TravelRecommenderAgent, RecipeAdvisorAgent], outputKey="recipe")
    @abstractmethod
    def plan(self, tripId: Annotated[str, MemoryId], topic: Annotated[str, V("topic")]) -> str:  # <2>
        ...
