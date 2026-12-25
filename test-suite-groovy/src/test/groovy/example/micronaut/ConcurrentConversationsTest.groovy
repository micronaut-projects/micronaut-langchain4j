package example.micronaut

import dev.langchain4j.data.message.AiMessage
import dev.langchain4j.memory.chat.MessageWindowChatMemory
import dev.langchain4j.model.chat.ChatModel
import dev.langchain4j.model.chat.request.ChatRequest
import dev.langchain4j.model.chat.response.ChatResponse
import io.micronaut.context.annotation.Primary
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Provider
import jakarta.inject.Singleton
import org.junit.jupiter.api.Test

import static org.junit.jupiter.api.Assertions.assertEquals

@Property(name = "spec.name", value = "ConcurrentConversationsTest")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@MicronautTest(startApplication = false)
class ConcurrentConversationsTest {

    @Test
    void conversationsStartedConcurrentlyDoNotShareMessages(AssistantWithMemory assistant) {
        List<String> messages = (0..<5000).collect { "message $it".toString() }
        List<String> responses = messages.parallelStream().map { assistant.chat(it).response }.toList()
        assertEquals(messages, responses)
    }

    @Test
    void eachConversationGetsANewBuilder(ChatModel model) {
        int builders = 0
        Provider<MessageWindowChatMemory.Builder> provider = {
            builders++
            MessageWindowChatMemory.builder().maxMessages(10)
        }
        AssistantWithMemory assistant = new AssistantWithMemory(provider, model)
        assistant.chat("one")
        assistant.chat("two")
        assertEquals(2, builders)
    }

    /**
     * Answers with the user messages of the conversation.
     */
    @Singleton
    @Primary
    @Requires(property = "spec.name", value = "ConcurrentConversationsTest")
    static class EchoChatModel implements ChatModel {
        @Override
        ChatResponse doChat(ChatRequest request) {
            String text = request.messages().collect { it.singleText() }.join(", ")
            ChatResponse.builder().aiMessage(AiMessage.from(text)).build()
        }
    }
}
