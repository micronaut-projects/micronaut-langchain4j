import { ChatModel } from "java:dev.langchain4j.model.chat";
import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { Testcontainers } from "java:org.testcontainers.junit.jupiter";
import { Friend } from "./Friend";

@Testcontainers({ disabledWithoutDocker: true })
@ExecuteOn(TaskExecutors.BLOCKING)
@MicronautTest({ startApplication: false, environments: ["ollama"] })
export class AiServiceTest {

    @Test
    testAiService(friend: Friend, languageModel: ChatModel): void {
        const result = friend.chat("Hello");

        Assertions.assertNotNull(result);
        Assertions.assertNotNull(languageModel);
    }
}
