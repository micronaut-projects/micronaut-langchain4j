from abc import ABC, abstractmethod
from typing import Annotated

from dev.langchain4j.agentic import Agent
from dev.langchain4j.service import V
from dev.langchain4j.service.decision import Decide
from micronaut.langchain4j.agentic.annotation import AgenticService


@AgenticService
class RefundAgent(ABC):

    @Agent(description="Detects the refund requests", outputKey="refund")
    @Decide("Is this a refund request?")
    @abstractmethod
    def is_refund(self, message: Annotated[str, V("message")]) -> bool:
        ...
