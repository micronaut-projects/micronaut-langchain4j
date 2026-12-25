package example.micronaut

import dev.langchain4j.data.message.AiMessage
import dev.langchain4j.data.message.UserMessage
import dev.langchain4j.memory.chat.MessageWindowChatMemory
import dev.langchain4j.model.chat.ChatModel
import dev.langchain4j.model.chat.request.ChatRequest
import dev.langchain4j.model.chat.response.ChatResponse
import io.micronaut.context.annotation.Primary
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@Property(name = "spec.name", value = "ConcurrentConversationsTest")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@MicronautTest(startApplication = false)
class ConcurrentConversationsTest {

    @Test
    fun conversationsStartedConcurrentlyDoNotShareMessages(assistant: AssistantWithMemory) {
        val messages = (0 until 5000).map { "message $it" }
        val responses = messages.parallelStream().map { assistant.chat(it).response }.toList()
        assertEquals(messages, responses)
    }

    @Test
    fun eachConversationGetsANewBuilder(model: ChatModel) {
        var builders = 0
        val assistant = AssistantWithMemory({
            builders++
            MessageWindowChatMemory.builder().maxMessages(10)
        }, model)
        assistant.chat("one")
        assistant.chat("two")
        assertEquals(2, builders)
    }
}

/**
 * Answers with the user messages of the conversation.
 */
@Singleton
@Primary
@Requires(property = "spec.name", value = "ConcurrentConversationsTest")
class EchoChatModel : ChatModel {
    override fun doChat(request: ChatRequest): ChatResponse {
        val text = request.messages().joinToString(", ") { (it as UserMessage).singleText() }
        return ChatResponse.builder().aiMessage(AiMessage.from(text)).build()
    }
}
