import { ToolExecutionRequest } from "java:dev.langchain4j.agent.tool";
import { AiMessage, SystemMessage, ToolExecutionResultMessage } from "java:dev.langchain4j.data.message";
import { ChatModel } from "java:dev.langchain4j.model.chat";
import { ChatRequest } from "java:dev.langchain4j.model.chat.request";
import { ChatResponse } from "java:dev.langchain4j.model.chat.response";
import { Primary, Requires } from "java:io.micronaut.context.annotation";
import { Singleton } from "java:jakarta.inject";
import { CompletableFuture } from "java:java.util.concurrent";
import type { JavaFuture } from "micronaut";

/**
 * Chat model of the `scripted-test` environment: it asks for the first tool it is offered, then answers with the
 * result of the tool, or, without tools, with the system message it received. The answers show what LangChain4j
 * read from the AI services and tools written in TypeScript, without a model server.
 */
@Singleton
@Primary
@Requires({ env: "scripted-test" })
export class ScriptedChatModel implements ChatModel.Required {

    doChat(request: ChatRequest): ChatResponse {
        const messages = [...request.messages()];
        const last = messages.at(-1);
        if (last instanceof ToolExecutionResultMessage) {
            return this.answer(`tool:${last.text()}`);
        }
        const tools = request.toolSpecifications();
        if (tools !== null && !tools.isEmpty()) {
            const call = ToolExecutionRequest.builder().id("1").name(tools.get(0).name()).arguments("{}").build();
            return ChatResponse.builder().aiMessage(AiMessage.from([call])).build();
        }
        let system = "";
        for (const message of messages) {
            if (message instanceof SystemMessage) {
                system = message.text();
            }
        }
        return this.answer(`system:${system}`);
    }

    // like the providers with a non-blocking HTTP client, for the asynchronous AI services
    doChatAsync(request: ChatRequest): JavaFuture<ChatResponse> {
        return CompletableFuture.completedFuture(this.doChat(request));
    }

    private answer(text: string): ChatResponse {
        return ChatResponse.builder().aiMessage(AiMessage.from(text)).build();
    }
}
