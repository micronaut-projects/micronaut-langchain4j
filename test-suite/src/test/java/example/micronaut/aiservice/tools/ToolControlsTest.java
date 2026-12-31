package example.micronaut.aiservice.tools;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.tool.policy.ToolApprovalRequest;
import example.micronaut.aiservice.approval.BankingAssistant;
import example.micronaut.aiservice.compensation.BookingAssistant;
import example.micronaut.aiservice.compensation.BookingTools;
import example.micronaut.aiservice.guardrails.DocumentAssistant;
import example.micronaut.aiservice.hints.AccountAssistant;
import io.micronaut.context.annotation.Primary;
import io.micronaut.context.annotation.Property;
import io.micronaut.context.annotation.Requires;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Property(name = "spec.name", value = "ToolControlsTest")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@Property(name = "langchain4j.open-ai.enabled", value = "false")
@Property(name = "langchain4j.ai-services.booking.compensate-on-tool-errors", value = "true")
@MicronautTest(startApplication = false)
class ToolControlsTest {

    @Test
    void theGuardrailValidatesTheArguments(DocumentAssistant assistant) {
        assertEquals("Content of docs/guide.txt", assistant.chat("read {\"path\":\"docs/guide.txt\"}"));
        assertTrue(assistant.chat("read {\"path\":\"docs/../secrets\"}").contains("Only the files of docs can be read"));
    }

    @Test
    void largeTransfersAreApprovedByTheApplication(BankingAssistant assistant) {
        assertEquals("Transferred 10.0", assistant.chat("1", "transferMoney {\"amount\":10}").content());

        ToolApprovalRequest request = assistant.chat("2", "transferMoney {\"amount\":100}").toolApprovalRequest();
        assertNotNull(request);
        Result<String> resumed = assistant.resume("2", request.approveAll());
        assertNull(resumed.toolApprovalRequest());
        assertEquals("Transferred 100.0", resumed.content());
    }

    @Test
    void onlyTheToolsWithSideEffectsNeedAnApproval(AccountAssistant assistant) {
        assertEquals("The balance is 42", assistant.chat("1", "balance {}").content());
        assertEquals("Added hello", assistant.chat("2", "addNote {\"note\":\"hello\"}").content());
        assertNotNull(assistant.chat("3", "close {}").toolApprovalRequest());
    }

    @Test
    void theBookingIsCancelledWhenThePaymentFails(BookingAssistant assistant, BookingTools tools) {
        assistant.chat("bookFlight {\"flight\":\"LX1\"}");
        assertEquals(Set.of("LX1"), tools.getFlights());

        assistant.chat("bookFlight {\"flight\":\"LX2\"};pay {}");
        assertEquals(Set.of("LX1"), tools.getFlights());

        assertTrue(assistant.chat("bookFlight {\"flight\":\"LX1\"}").contains("LX1 is already booked"));
        // the booking of the first invocation is not the one of this invocation to cancel
        assistant.chat("bookFlight {\"flight\":\"LX1\"};pay {}");
        assertEquals(Set.of("LX1"), tools.getFlights());
    }

    /**
     * Asks for the tool calls of the user message, then answers with the result of the last one.
     */
    @Singleton
    @Primary
    @Requires(property = "spec.name", value = "ToolControlsTest")
    static class ToolCallingModel implements ChatModel {

        @Override
        public ChatResponse doChat(ChatRequest request) {
            ChatMessage last = request.messages().getLast();
            if (last instanceof ToolExecutionResultMessage result) {
                return ChatResponse.builder().aiMessage(AiMessage.from(result.text())).build();
            }
            List<ToolExecutionRequest> calls = Stream.of(((UserMessage) last).singleText().split(";"))
                .map(call -> call.split(" ", 2))
                .map(call -> ToolExecutionRequest.builder().id(call[0]).name(call[0]).arguments(call[1]).build())
                .toList();
            return ChatResponse.builder().aiMessage(AiMessage.from(calls)).build();
        }
    }
}
