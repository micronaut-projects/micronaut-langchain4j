from typing import Annotated

from dev.langchain4j.data.message import AiMessage
from dev.langchain4j.model.chat import ChatModel
from dev.langchain4j.model.chat.request import ChatRequest
from dev.langchain4j.model.chat.response import ChatResponse
from jakarta.inject import Inject, Singleton
from micronaut.context.annotation import Primary, Property, Requires
from micronaut.test.extensions.junit5.annotation import MicronautTest
from org.junit.jupiter.api import Test

from example.micronaut.agentic.TripHistory import TripHistory
from example.micronaut.agentic.TripPlannerAgent import TripPlannerAgent


@Property(name="langchain4j.ollama.enabled", value="false")
@Property(name="spec.name", value="TripPlannerAgentTest")
@MicronautTest(startApplication=False)
class TripPlannerAgentTest:
    planner: Annotated[TripPlannerAgent, Inject]
    history: Annotated[TripHistory, Inject]

    @Test
    def the_trip_is_rolled_back_to_a_step(self):
        assert self.planner.plan("trip-1", "jazz") == "Pizza"
        assert list(self.history.steps("trip-1")) == ["suggest_recipe", "recommend_country"]

        scope = self.history.rollbackTo("trip-1", "recommend_country")
        assert scope.readState("country") == "Italy"
        assert not scope.hasState("recipe")


@Singleton
@Primary
@Requires(property="spec.name", value="TripPlannerAgentTest")
class TravelModel(ChatModel):

    def doChat(self, request: ChatRequest) -> ChatResponse:
        user = request.messages().getLast().singleText()
        return ChatResponse.builder().aiMessage(AiMessage.from_("Italy" if "travel expert" in user else "Pizza")).build()
