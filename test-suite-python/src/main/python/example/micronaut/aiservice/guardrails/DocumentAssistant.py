from abc import ABC, abstractmethod

from micronaut.langchain4j.annotation import AiService

from .DocumentTools import DocumentTools


@AiService(tools=[DocumentTools])
class DocumentAssistant(ABC):

    @abstractmethod
    def chat(self, user_message: str) -> str:
        ...
