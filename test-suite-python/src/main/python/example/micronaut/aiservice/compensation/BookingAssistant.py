from abc import ABC, abstractmethod

from micronaut.langchain4j.annotation import AiService

from .BookingTools import BookingTools


@AiService(named="booking", tools=[BookingTools])
class BookingAssistant(ABC):

    @abstractmethod
    def chat(self, user_message: str) -> str:
        ...
