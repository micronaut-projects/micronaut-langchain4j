import { AiMessage } from "java:dev.langchain4j.data.message";
import { ChatModel } from "java:dev.langchain4j.model.chat";
import { ChatRequest } from "java:dev.langchain4j.model.chat.request";
import { ChatResponse } from "java:dev.langchain4j.model.chat.response";
import { Primary, Requires } from "java:io.micronaut.context.annotation";
import { Singleton } from "java:jakarta.inject";

@Singleton
@Primary
@Requires({ env: "agentic-test" })
export class AgenticTestChatModel implements ChatModel.Required {

    doChat(request: ChatRequest): ChatResponse {
        return ChatResponse.builder()
            .aiMessage(AiMessage.from("agentic test response"))
            .build();
    }
}
