import { AiMessage, ImageContent, PdfFileContent, TextContent, UserMessage } from "java:dev.langchain4j.data.message";
import { ChatModel } from "java:dev.langchain4j.model.chat";
import { ChatRequest } from "java:dev.langchain4j.model.chat.request";
import { ChatResponse } from "java:dev.langchain4j.model.chat.response";
import { Primary, Property, Requires } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Singleton } from "java:jakarta.inject";
import { URI } from "java:java.net";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { PictureDescriber } from "./PictureDescriber";

@Property({ name: "spec.name", value: "PictureDescriberTest" })
@Property({ name: "langchain4j.ollama.enabled", value: "false" })
@MicronautTest({ startApplication: false })
export class PictureDescriberTest {

    @Test
    sendsThePicture(describer: PictureDescriber): void {
        Assertions.assertEquals("text:What is it?|image:https://example.com/cat.png",
            describer.describe("What is it?", "https://example.com/cat.png"));
    }

    @Test
    sendsTheDocument(describer: PictureDescriber): void {
        Assertions.assertEquals("text:Summarize the risks of this document|pdf:https://example.com/report.pdf",
            describer.summarize("risks", URI.create("https://example.com/report.pdf")));
    }
}

/**
 * Answers with the contents of the user message.
 */
@Singleton
@Primary
@Requires({ property: "spec.name", value: "PictureDescriberTest" })
export class EchoChatModel implements ChatModel.Required {

    doChat(request: ChatRequest): ChatResponse {
        const described: string[] = [];
        // the messages before the last one are those the chat memory holds
        const message = [...request.messages()].at(-1);
        if (message instanceof UserMessage) {
            for (const content of message.contents()) {
                if (content instanceof TextContent) {
                    described.push(`text:${content.text()}`);
                } else if (content instanceof ImageContent) {
                    described.push(`image:${content.image().url()}`);
                } else if (content instanceof PdfFileContent) {
                    described.push(`pdf:${content.pdfFile().url()}`);
                }
            }
        }
        return ChatResponse.builder().aiMessage(AiMessage.from(described.join("|"))).build();
    }
}
