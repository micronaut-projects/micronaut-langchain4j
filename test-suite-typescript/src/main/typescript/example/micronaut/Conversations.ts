import { ChatMemory } from "java:dev.langchain4j.memory";
import { MessageWindowChatMemory } from "java:dev.langchain4j.memory.chat";
import { BeanProvider } from "java:io.micronaut.context";
import { OneObject } from "java:io.micronaut.context.typescript";
import { Singleton } from "java:jakarta.inject";

/** The conversations. They are apart from the assistant, which waits for the model: a bean of one object may not block. */
@Singleton
@OneObject // the conversations are shared by all event loops
export class Conversations {

    private readonly memories = new Map<string, ChatMemory>();

    constructor(private readonly messageWindowChatMemoryBuilder: BeanProvider<MessageWindowChatMemory.Builder>) {
    }

    start(): string {
        const memoryId = crypto.randomUUID();
        this.memories.set(memoryId, this.messageWindowChatMemoryBuilder.get()
            .id(memoryId)
            .build());
        return memoryId;
    }

    get(memoryId: string): ChatMemory {
        const chatMemory = this.memories.get(memoryId);
        if (chatMemory === undefined) {
            throw new Error(`Unknown conversation: ${memoryId}`);
        }
        return chatMemory;
    }
}
