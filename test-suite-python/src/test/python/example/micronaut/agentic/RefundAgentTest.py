from typing import Annotated

from dev.langchain4j.model.decision import DecisionModel
from dev.langchain4j.model.decision.request import DecisionRequest
from dev.langchain4j.model.decision.response import DecisionResponse, YesNoAnswer
from jakarta.inject import Inject, Singleton
from micronaut.context.annotation import Property, Requires
from micronaut.test.extensions.junit5.annotation import MicronautTest
from org.junit.jupiter.api import Test

from example.micronaut.agentic.RefundAgent import RefundAgent


@Property(name="spec.name", value="RefundAgentTest")
@Property(name="langchain4j.ollama.enabled", value="false")
@Property(name="langchain4j.open-ai.enabled", value="false")
@MicronautTest(startApplication=False)
class RefundAgentTest:
    agent: Annotated[RefundAgent, Inject]

    @Test
    def detects_the_refund_requests(self):
        assert self.agent.is_refund("I want my money back")
        assert not self.agent.is_refund("How do I log in?")


@Singleton
@Requires(property="spec.name", value="RefundAgentTest")
class MoneyDecisionModel(DecisionModel):

    def doDecide(self, request: DecisionRequest) -> DecisionResponse:
        response = DecisionResponse.builder()
        probability = 0.9 if "money" in request.input().fields().toString() else 0.1
        for name in request.questions().keySet():
            response.answer(name, YesNoAnswer.from_(probability))
        return response.build()
