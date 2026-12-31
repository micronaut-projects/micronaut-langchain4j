import { AiMessage } from "java:dev.langchain4j.data.message";
import { StreamingChatModel } from "java:dev.langchain4j.model.chat";
import { ChatRequest } from "java:dev.langchain4j.model.chat.request";
import { ChatResponse, StreamingChatResponseHandler } from "java:dev.langchain4j.model.chat.response";
import { Primary, Requires } from "java:io.micronaut.context.annotation";
import { Singleton } from "java:jakarta.inject";

/**
 * Streaming chat model of the `scripted-test` environment: it streams "micro" and "naut".
 */
@Singleton
@Primary
@Requires({ env: "scripted-test" })
export class ScriptedStreamingChatModel implements StreamingChatModel.Required {

    doChat(request: ChatRequest, handler: StreamingChatResponseHandler): void {
        handler.onPartialResponse("micro");
        handler.onPartialResponse("naut");
        handler.onCompleteResponse(ChatResponse.builder().aiMessage(AiMessage.from("micronaut")).build());
    }
}
