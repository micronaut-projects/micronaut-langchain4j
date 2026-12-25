import { ChatModelListener, ChatModelResponseContext } from "java:dev.langchain4j.model.chat.listener";
import { Singleton } from "java:jakarta.inject";
import { Logger } from "micronaut";

const LOG = new Logger("example.micronaut.observability.TokenUsageListener");

@Singleton // <1>
export class TokenUsageListener implements ChatModelListener.Required {

    onResponse(responseContext: ChatModelResponseContext): void { // <2>
        const tokenUsage = responseContext.chatResponse().tokenUsage();
        LOG.info(`Tokens used: ${tokenUsage}`);
    }
}
