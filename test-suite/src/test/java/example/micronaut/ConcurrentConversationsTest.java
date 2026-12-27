package example.micronaut;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import io.micronaut.context.annotation.Primary;
import io.micronaut.context.annotation.Property;
import io.micronaut.context.annotation.Requires;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Property(name = "spec.name", value = "ConcurrentConversationsTest")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@Property(name = "langchain4j.chat-memory-store.neo4j.enabled", value = "false")
@Property(name = "langchain4j.chat-memory-store.cassandra.enabled", value = "false")
@Property(name = "langchain4j.chat-memory-store.redis.enabled", value = "false")
@MicronautTest(startApplication = false)
class ConcurrentConversationsTest {

    @Test
    void conversationsStartedConcurrentlyDoNotShareMessages(AssistantWithMemory assistant) {
        List<String> messages = IntStream.range(0, 5000).mapToObj(i -> "message " + i).toList();
        List<String> responses = messages.parallelStream().map(message -> assistant.chat(message).response()).toList();
        assertEquals(messages, responses);
    }

    @Test
    void eachConversationGetsANewBuilder(ChatModel model) {
        AtomicInteger builders = new AtomicInteger();
        AssistantWithMemory assistant = new AssistantWithMemory(() -> {
            builders.incrementAndGet();
            return MessageWindowChatMemory.builder().maxMessages(10);
        }, model);
        assistant.chat("one");
        assistant.chat("two");
        assertEquals(2, builders.get());
    }

    /**
     * Answers with the user messages of the conversation.
     */
    @Singleton
    @Primary
    @Requires(property = "spec.name", value = "ConcurrentConversationsTest")
    static class EchoChatModel implements ChatModel {
        @Override
        public ChatResponse doChat(ChatRequest request) {
            String text = request.messages().stream()
                .map(message -> ((UserMessage) message).singleText())
                .collect(Collectors.joining(", "));
            return ChatResponse.builder().aiMessage(AiMessage.from(text)).build();
        }
    }
}
