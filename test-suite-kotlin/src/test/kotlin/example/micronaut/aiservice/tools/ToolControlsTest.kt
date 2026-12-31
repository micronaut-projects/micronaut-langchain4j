package example.micronaut.aiservice.tools

import dev.langchain4j.agent.tool.ToolExecutionRequest
import dev.langchain4j.data.message.AiMessage
import dev.langchain4j.data.message.ToolExecutionResultMessage
import dev.langchain4j.data.message.UserMessage
import dev.langchain4j.model.chat.ChatModel
import dev.langchain4j.model.chat.request.ChatRequest
import dev.langchain4j.model.chat.response.ChatResponse
import example.micronaut.aiservice.approval.BankingAssistant
import example.micronaut.aiservice.compensation.BookingAssistant
import example.micronaut.aiservice.compensation.BookingTools
import example.micronaut.aiservice.guardrails.DocumentAssistant
import example.micronaut.aiservice.hints.AccountAssistant
import io.micronaut.context.annotation.Primary
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@Property(name = "spec.name", value = "ToolControlsTest")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@Property(name = "langchain4j.open-ai.enabled", value = "false")
@Property(name = "langchain4j.ai-services.booking.compensate-on-tool-errors", value = "true")
@MicronautTest(startApplication = false)
internal class ToolControlsTest {

    @Test
    fun theGuardrailValidatesTheArguments(assistant: DocumentAssistant) {
        assertEquals("Content of docs/guide.txt", assistant.chat("""read {"path":"docs/guide.txt"}"""))
        assertTrue(assistant.chat("""read {"path":"docs/../secrets"}""").contains("Only the files of docs can be read"))
    }

    @Test
    fun largeTransfersAreApprovedByTheApplication(assistant: BankingAssistant) {
        assertEquals("Transferred 10.0", assistant.chat("1", """transferMoney {"amount":10}""").content())

        val request = assistant.chat("2", """transferMoney {"amount":100}""").toolApprovalRequest()
        assertNotNull(request)
        val resumed = assistant.resume("2", request!!.approveAll())
        assertNull(resumed.toolApprovalRequest())
        assertEquals("Transferred 100.0", resumed.content())
    }

    @Test
    fun onlyTheToolsWithSideEffectsNeedAnApproval(assistant: AccountAssistant) {
        assertEquals("The balance is 42", assistant.chat("1", "balance {}").content())
        assertEquals("Added hello", assistant.chat("2", """addNote {"note":"hello"}""").content())
        assertNotNull(assistant.chat("3", "close {}").toolApprovalRequest())
    }

    @Test
    fun theBookingIsCancelledWhenThePaymentFails(assistant: BookingAssistant, tools: BookingTools) {
        assistant.chat("""bookFlight {"flight":"LX1"}""")
        assertEquals(setOf("LX1"), tools.flights)

        assistant.chat("""bookFlight {"flight":"LX2"};pay {}""")
        assertEquals(setOf("LX1"), tools.flights)

        assertTrue(assistant.chat("""bookFlight {"flight":"LX1"}""").contains("LX1 is already booked"))
        // the booking of the first invocation is not the one of this invocation to cancel
        assistant.chat("""bookFlight {"flight":"LX1"};pay {}""")
        assertEquals(setOf("LX1"), tools.flights)
    }

    /**
     * Asks for the tool calls of the user message, then answers with the result of the last one.
     */
    @Singleton
    @Primary
    @Requires(property = "spec.name", value = "ToolControlsTest")
    class ToolCallingModel : ChatModel {

        override fun doChat(request: ChatRequest): ChatResponse {
            val last = request.messages().last()
            if (last is ToolExecutionResultMessage) {
                return ChatResponse.builder().aiMessage(AiMessage.from(last.text())).build()
            }
            val calls = (last as UserMessage).singleText().split(";").map {
                val (name, arguments) = it.split(" ", limit = 2)
                ToolExecutionRequest.builder().id(name).name(name).arguments(arguments).build()
            }
            return ChatResponse.builder().aiMessage(AiMessage.from(calls)).build()
        }
    }
}
