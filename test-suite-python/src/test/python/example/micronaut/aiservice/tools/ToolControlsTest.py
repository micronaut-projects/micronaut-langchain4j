from typing import Annotated

from dev.langchain4j.agent.tool import ToolExecutionRequest
from dev.langchain4j.data.message import AiMessage, ToolExecutionResultMessage
from dev.langchain4j.model.chat import ChatModel
from dev.langchain4j.model.chat.request import ChatRequest
from dev.langchain4j.model.chat.response import ChatResponse
from jakarta.inject import Inject, Singleton
from java.util import ArrayList
from micronaut.context.annotation import Primary, Property, Requires
from micronaut.test.extensions.junit5.annotation import MicronautTest
from org.junit.jupiter.api import Test

from example.micronaut.aiservice.approval.BankingAssistant import BankingAssistant
from example.micronaut.aiservice.compensation.BookingAssistant import BookingAssistant
from example.micronaut.aiservice.compensation.BookingTools import BookingTools
from example.micronaut.aiservice.guardrails.DocumentAssistant import DocumentAssistant
from example.micronaut.aiservice.hints.AccountAssistant import AccountAssistant


@Property(name="spec.name", value="ToolControlsTest")
@Property(name="langchain4j.ollama.enabled", value="false")
@Property(name="langchain4j.open-ai.enabled", value="false")
@Property(name="langchain4j.ai-services.booking.compensate-on-tool-errors", value="true")
@MicronautTest(startApplication=False)
class ToolControlsTest:
    documents: Annotated[DocumentAssistant, Inject]
    banking: Annotated[BankingAssistant, Inject]
    account: Annotated[AccountAssistant, Inject]
    booking: Annotated[BookingAssistant, Inject]
    booking_tools: Annotated[BookingTools, Inject]

    @Test
    def the_guardrail_validates_the_arguments(self):
        assert self.documents.chat('read {"path":"docs/guide.txt"}') == "Content of docs/guide.txt"
        assert "Only the files of docs can be read" in self.documents.chat('read {"path":"docs/../secrets"}')

    @Test
    def large_transfers_are_approved_by_the_application(self):
        assert self.banking.chat("1", 'transferMoney {"amount":10}').content() == "Transferred 10.0"

        request = self.banking.chat("2", 'transferMoney {"amount":100}').toolApprovalRequest()
        assert request is not None
        resumed = self.banking.resume("2", request.approveAll())
        assert resumed.toolApprovalRequest() is None
        assert resumed.content() == "Transferred 100.0"

    @Test
    def only_the_tools_with_side_effects_need_an_approval(self):
        assert self.account.chat("1", "balance {}").content() == "The balance is 42"
        assert self.account.chat("2", 'addNote {"note":"hello"}').content() == "Added hello"
        assert self.account.chat("3", "close {}").toolApprovalRequest() is not None

    @Test
    def the_booking_is_cancelled_when_the_payment_fails(self):
        self.booking.chat('bookFlight {"flight":"LX1"}')
        assert self.booking_tools.booked() == "LX1"

        self.booking.chat('bookFlight {"flight":"LX2"};pay {}')
        assert self.booking_tools.booked() == "LX1"

        assert "LX1 is already booked" in self.booking.chat('bookFlight {"flight":"LX1"}')
        # the booking of the first invocation is not the one of this invocation to cancel
        self.booking.chat('bookFlight {"flight":"LX1"};pay {}')
        assert self.booking_tools.booked() == "LX1"


# Asks for the tool calls of the user message, then answers with the result of the last one.
@Singleton
@Primary
@Requires(property="spec.name", value="ToolControlsTest")
class ToolCallingModel(ChatModel):

    def doChat(self, request: ChatRequest) -> ChatResponse:
        last = request.messages().getLast()
        if isinstance(last, ToolExecutionResultMessage):
            return ChatResponse.builder().aiMessage(AiMessage.from_(last.text())).build()
        calls = ArrayList()
        for call in last.singleText().split(";"):
            name, arguments = call.split(" ", 1)
            calls.add(ToolExecutionRequest.builder().id(name).name(name).arguments(arguments).build())
        return ChatResponse.builder().aiMessage(AiMessage.builder().toolExecutionRequests(calls).build()).build()
