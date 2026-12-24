import { Property } from "java:io.micronaut.context.annotation";
import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { Testcontainers } from "java:org.testcontainers.junit.jupiter";
import { AssistantWithMemory } from "./AssistantWithMemory";

@Property({ name: "langchain4j.chat-memory-store.neo4j.enabled", value: "false" })
@Property({ name: "langchain4j.chat-memory-store.cassandra.enabled", value: "false" })
@Property({ name: "langchain4j.chat-memory-store.redis.enabled", value: "false" })
@Testcontainers({ disabledWithoutDocker: true })
@ExecuteOn(TaskExecutors.BLOCKING)
@MicronautTest({ startApplication: false, environments: ["ollama"] })
export class AssistantWithMemoryTest {

    //tag::test[]
    @Test
    chatWithMemory(assistant: AssistantWithMemory): void {
        const johnConversation = assistant.chat("Let me introduce myself. My name is John");
        const johnConversationId = johnConversation.memoryId;
        Assertions.assertNotNull(johnConversationId);
        const aegonConversation = assistant.chat("Let me introduce myself. My name is Dan");
        const aegonConversationId = aegonConversation.memoryId;
        Assertions.assertNotNull(aegonConversationId);
        let answer = assistant.continueChat(johnConversationId, "What's my name?");
        Assertions.assertTrue(answer.response.toLowerCase().includes("john"), answer.response);
        answer = assistant.continueChat(aegonConversationId, "What's my name?");
        Assertions.assertTrue(answer.response.toLowerCase().includes("dan"), answer.response);
    }
    //end::test[]
}
