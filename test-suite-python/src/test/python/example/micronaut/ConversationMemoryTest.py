from typing import Annotated

from dev.langchain4j.data.message import AiMessage
from dev.langchain4j.memory.chat import MessageWindowChatMemory
from dev.langchain4j.model.chat import ChatModel
from dev.langchain4j.model.chat.request import ChatRequest
from dev.langchain4j.model.chat.response import ChatResponse
from jakarta.inject import Inject, Singleton
from micronaut.context.annotation import Primary, Property, Requires
from micronaut.test.extensions.junit5.annotation import MicronautTest
from org.junit.jupiter.api import Test

from example.micronaut.AssistantWithMemory import AssistantWithMemory


# Answers with the user messages of the conversation.
@Singleton
@Primary
@Requires(property="spec.name", value="ConversationMemoryTest")
class EchoChatModel(ChatModel):

    def doChat(self, chat_request: ChatRequest) -> ChatResponse:
        messages = [message.singleText() for message in chat_request.messages() if hasattr(message, "singleText")]
        return ChatResponse.builder().aiMessage(AiMessage.from_(", ".join(messages))).build()


class BuilderProvider:

    def __init__(self):
        self.builders = 0

    def get(self):
        self.builders += 1
        return MessageWindowChatMemory.builder().maxMessages(10)


# The Python runtime of the tests does not allow new threads, so unlike the Java, Kotlin and Groovy suites this
# test checks that the conversations do not share a builder instead of starting them concurrently.
@Property(name="spec.name", value="ConversationMemoryTest")
@Property(name="langchain4j.ollama.enabled", value="false")
@MicronautTest(startApplication=False)
class ConversationMemoryTest:
    assistant: Annotated[AssistantWithMemory, Inject]
    model: Annotated[ChatModel, Inject]

    @Test
    def each_conversation_has_its_own_messages(self):
        first = self.assistant.chat("one")
        second = self.assistant.chat("two")
        assert self.assistant.chat("three", first.memory_id).response == "one, three"
        assert second.response == "two"

    @Test
    def each_conversation_gets_a_new_builder(self):
        provider = BuilderProvider()
        assistant = AssistantWithMemory(provider, self.model)
        assistant.chat("one")
        assistant.chat("two")
        assert provider.builders == 2
