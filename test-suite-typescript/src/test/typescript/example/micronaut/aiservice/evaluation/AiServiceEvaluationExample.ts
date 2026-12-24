import { ChatModel } from "java:dev.langchain4j.model.chat";
import { Property } from "java:io.micronaut.context.annotation";
import { EvaluationRequest, RelevancyEvaluator } from "java:io.micronaut.langchain4j.evaluation";
import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { Testcontainers } from "java:org.testcontainers.junit.jupiter";
import { EvaluatingFriend } from "./EvaluatingFriend";

@Property({ name: "spec.name", value: "AiServiceEvaluationExample" })
@Testcontainers({ disabledWithoutDocker: true })
@ExecuteOn(TaskExecutors.BLOCKING)
@MicronautTest({ startApplication: false, environments: ["ollama"] })
export class AiServiceEvaluationExample {

    @Test
    evaluatesAiServiceResponse(friend: EvaluatingFriend, chatModel: ChatModel): void {
        const userText = "Reply with exactly: Micronaut is a JVM framework.";
        const response = friend.chat(userText);

        const evaluator = new RelevancyEvaluator(chatModel);
        const evaluation = evaluator.evaluate(EvaluationRequest.from(userText, response));

        Assertions.assertNotNull(evaluation);
        Assertions.assertFalse(evaluation.feedback().trim() === "");
    }
}
