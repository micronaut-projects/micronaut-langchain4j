import { AiMessage } from "java:dev.langchain4j.data.message";
import { Capability, ChatModel } from "java:dev.langchain4j.model.chat";
import { ChatRequest } from "java:dev.langchain4j.model.chat.request";
import { ChatResponse } from "java:dev.langchain4j.model.chat.response";
import { Primary, Requires } from "java:io.micronaut.context.annotation";
import { OneObject } from "java:io.micronaut.context.typescript";
import { Singleton } from "java:jakarta.inject";
import { Set } from "java:java.util";

@Singleton
@OneObject // the test reads the request that the model got
@Primary
@Requires({ env: "structured-output" })
export class StructuredOutputChatModel implements ChatModel.Required {

    private static readonly TALK = { title: "Structured outputs", reason: "You like LLMs", score: 5 };

    lastRequest: ChatRequest | null = null;

    doChat(request: ChatRequest): ChatResponse {
        this.lastRequest = request;
        const answer = request.responseFormat().jsonSchema().name().startsWith("List_of_")
            ? { values: [StructuredOutputChatModel.TALK] }
            : StructuredOutputChatModel.TALK;
        return ChatResponse.builder().aiMessage(AiMessage.from(JSON.stringify(answer))).build();
    }

    supportedCapabilities(): Set<Capability> {
        return Set.of(Capability.RESPONSE_FORMAT_JSON_SCHEMA);
    }
}
