import { ChatModel } from "java:dev.langchain4j.model.chat";
import { Bean, Factory, Primary, Property, Requires } from "java:io.micronaut.context.annotation";
import { RelevancyEvaluator } from "java:io.micronaut.langchain4j.evaluation";
import { EvaluationAssertions, EvaluationSample, EvaluationSamplesSource, ScriptedChatModel } from "java:io.micronaut.langchain4j.test";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject, Named } from "java:jakarta.inject";
import { ParameterizedTest } from "java:org.junit.jupiter.params";
import { SupportAssistant } from "./SupportAssistant";

@Property({ name: "spec.name", value: "SupportAssistantEvaluationTest" })
@Property({ name: "langchain4j.ollama.enabled", value: "false" })
@Property({ name: "langchain4j.evaluation.chat-model", value: "judge" }) // <1>
@MicronautTest({ startApplication: false })
export class SupportAssistantEvaluationTest {

    @Inject
    private assistant!: SupportAssistant;

    @Inject
    private relevancy!: RelevancyEvaluator; // <2>

    @ParameterizedTest
    @EvaluationSamplesSource("samples/support.yml") // <3>
    answersEachSample(sample: EvaluationSample): void {
        const answer = this.assistant.answer(sample.input());
        EvaluationAssertions.assertPasses(sample, this.relevancy.evaluate(sample.request(answer))); // <4>
    }
}

@Factory
@Requires({ property: "spec.name", value: "SupportAssistantEvaluationTest" })
export class Models {

    @Bean
    @Primary
    assistantModel(): ChatModel { // <5>
        return ScriptedChatModel.builder()
            .whenUserMessageContains("native").respond("Yes, with GraalVM.")
            .otherwise("Micronaut is a JVM framework for microservices.")
            .build();
    }

    @Bean
    @Named("judge")
    judge(): ChatModel {
        return ScriptedChatModel.respondingWith("PASS\nThe answer is relevant.");
    }
}
