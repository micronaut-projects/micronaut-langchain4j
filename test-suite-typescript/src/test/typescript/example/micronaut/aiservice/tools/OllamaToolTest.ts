import { Property } from "java:io.micronaut.context.annotation";
import { OllamaUtils } from "java:io.micronaut.langchain4j.testutils";
import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { DisabledIfEnvironmentVariable } from "java:org.junit.jupiter.api.condition";
import { Testcontainers } from "java:org.testcontainers.junit.jupiter";
import { CompanyBot } from "./CompanyBot";

@Property({ name: "langchain4j.ollama.model-name", value: OllamaUtils.TOOL_MODEL_NAME })
@Testcontainers({ disabledWithoutDocker: true })
@ExecuteOn(TaskExecutors.BLOCKING)
@MicronautTest({ startApplication: false, environments: ["ollama"] })
@DisabledIfEnvironmentVariable({ named: "CI", matches: ".*" })
export class OllamaToolTest {

    @Test
    testInjectTools(bot: CompanyBot): void {
        const response = bot.ask("When was the PRIVACY document updated?");

        Assertions.assertTrue(response.includes("2013"), response);
    }
}
