import { UserMessage } from "java:dev.langchain4j.data.message";
import { ChatModel } from "java:dev.langchain4j.model.chat";
import { Singleton } from "java:jakarta.inject";
import { Conversations } from "./Conversations";
import { MemoryIdAndResponse } from "./MemoryIdAndResponse";

@Singleton
export class AssistantWithMemory {

    constructor(private readonly conversations: Conversations,
                private readonly model: ChatModel) {
    }

    chat(message: string): MemoryIdAndResponse {
        return this.continueChat(this.conversations.start(), message);
    }

    continueChat(conversationId: string, message: string): MemoryIdAndResponse {
        const chatMemory = this.conversations.get(conversationId);
        chatMemory.add(UserMessage.from(message));
        const answer = this.model.chat(chatMemory.messages()).aiMessage();
        chatMemory.add(answer);
        return new MemoryIdAndResponse(conversationId, answer.text());
    }
}
