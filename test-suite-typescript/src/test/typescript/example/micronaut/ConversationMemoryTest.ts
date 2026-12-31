import { AiMessage, UserMessage } from "java:dev.langchain4j.data.message";
import { MessageWindowChatMemory } from "java:dev.langchain4j.memory.chat";
import { ChatModel } from "java:dev.langchain4j.model.chat";
import { ChatRequest } from "java:dev.langchain4j.model.chat.request";
import { ChatResponse } from "java:dev.langchain4j.model.chat.response";
import { Primary, Property, Requires } from "java:io.micronaut.context.annotation";
import { BeanCreatedEvent, BeanCreatedEventListener } from "java:io.micronaut.context.event";
import { OneObject } from "java:io.micronaut.context.typescript";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Singleton } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { AssistantWithMemory } from "./AssistantWithMemory";

/** Answers with the user messages of the conversation. */
@Singleton
@Primary
@Requires({ property: "spec.name", value: "ConversationMemoryTest" })
export class EchoChatModel implements ChatModel.Required {

    doChat(request: ChatRequest): ChatResponse {
        const texts = [...request.messages()]
            .filter(message => message instanceof UserMessage)
            .map(message => message.singleText());
        return ChatResponse.builder().aiMessage(AiMessage.from(texts.join(", "))).build();
    }
}

/** Counts the builders that the application context creates. */
@Singleton
@OneObject
@Requires({ property: "spec.name", value: "ConversationMemoryTest" })
export class CreatedBuilders implements BeanCreatedEventListener<MessageWindowChatMemory.Builder> {

    private created = 0;

    onCreated(event: BeanCreatedEvent<MessageWindowChatMemory.Builder>): MessageWindowChatMemory.Builder {
        this.created++;
        return event.getBean();
    }

    count(): number {
        return this.created;
    }
}

@Property({ name: "spec.name", value: "ConversationMemoryTest" })
@Property({ name: "langchain4j.ollama.enabled", value: "false" })
@Property({ name: "langchain4j.chat-memory-store.neo4j.enabled", value: "false" })
@Property({ name: "langchain4j.chat-memory-store.cassandra.enabled", value: "false" })
@Property({ name: "langchain4j.chat-memory-store.redis.enabled", value: "false" })
@MicronautTest({ startApplication: false })
export class ConversationMemoryTest {

    @Test
    eachConversationHasItsOwnMessages(assistant: AssistantWithMemory): void {
        const first = assistant.chat("one");
        const second = assistant.chat("two");
        Assertions.assertEquals("one, three", assistant.continueChat(first.memoryId, "three").response);
        Assertions.assertEquals("two", second.response);
    }

    @Test
    eachConversationGetsANewBuilder(assistant: AssistantWithMemory, builders: CreatedBuilders): void {
        const before = builders.count();
        assistant.chat("one");
        assistant.chat("two");
        Assertions.assertEquals(before + 2, builders.count());
    }
}
