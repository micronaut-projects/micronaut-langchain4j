from abc import ABC, abstractmethod
from typing import Annotated

from dev.langchain4j.service import MemoryId, Result, UserMessage
from dev.langchain4j.service.tool.policy import ToolApprovalResponse
from micronaut.langchain4j.annotation import AiService

from .AccountTools import AccountTools


@AiService(named="account", tools=[AccountTools])
class AccountAssistant(ABC):

    @abstractmethod
    def chat(self, id: Annotated[str, MemoryId], message: Annotated[str, UserMessage]) -> Result[str]:
        ...

    @abstractmethod
    def resume(self, id: Annotated[str, MemoryId], response: ToolApprovalResponse) -> Result[str]:
        ...
