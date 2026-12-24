import { DecisionModel } from "java:dev.langchain4j.model.decision";
import { ChoiceQuestion, DecisionRequest } from "java:dev.langchain4j.model.decision.request";
import { ChoiceAnswer, DecisionResponse, YesNoAnswer } from "java:dev.langchain4j.model.decision.response";
import { Property, Requires } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject, Singleton } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { Team } from "./Team";
import { TicketTriage } from "./TicketTriage";

@Property({ name: "spec.name", value: "TicketTriageTest" })
@Property({ name: "langchain4j.ollama.enabled", value: "false" })
@MicronautTest({ startApplication: false })
export class TicketTriageTest {

    @Inject
    private triage!: TicketTriage;

    @Test
    triagesTickets(): void {
        const { triage } = this;
        Assertions.assertFalse(triage.isSpam("I was charged twice"));
        Assertions.assertEquals(Team.BILLING, triage.route("I was charged twice"));
        const choice = triage.routeWithProbabilities("I was charged twice");
        // what a Choice holds are the constants of the Java enum
        Assertions.assertEquals("BILLING", `${choice.value()}`);
        Assertions.assertTrue([...choice.probabilities().values()].includes(0.9));
    }
}

/**
 * Answers no to the yes/no questions and chooses the first option of the other questions.
 */
@Singleton
@Requires({ property: "spec.name", value: "TicketTriageTest" })
export class FirstOptionDecisionModel implements DecisionModel.Required {

    doDecide(request: DecisionRequest): DecisionResponse {
        const response = DecisionResponse.builder();
        request.questions().forEach((name, question) => {
            if (question instanceof ChoiceQuestion) {
                const options = [...question.options().keySet()];
                const answer = ChoiceAnswer.builder().value(options[0]).options(options);
                options.forEach((option, index) => answer.probability(option, index === 0 ? 0.9 : 0.1));
                response.answer(name, answer.build());
            } else {
                response.answer(name, YesNoAnswer.of(0.1));
            }
        });
        return response.build();
    }
}
