package example.micronaut.agentic;

import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.decision.request.DecisionRequest;
import dev.langchain4j.model.decision.request.FieldsInput;
import dev.langchain4j.model.decision.response.DecisionResponse;
import dev.langchain4j.model.decision.response.YesNoAnswer;
import io.micronaut.context.annotation.Property;
import io.micronaut.context.annotation.Requires;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Property(name = "spec.name", value = "RefundAgentTest")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@Property(name = "langchain4j.open-ai.enabled", value = "false")
@MicronautTest(startApplication = false)
class RefundAgentTest {

    @Test
    void detectsTheRefundRequests(RefundAgent agent) {
        assertTrue(agent.isRefund("I want my money back"));
        assertFalse(agent.isRefund("How do I log in?"));
    }

    @Singleton
    @Requires(property = "spec.name", value = "RefundAgentTest")
    static class MoneyDecisionModel implements DecisionModel {

        @Override
        public DecisionResponse doDecide(DecisionRequest request) {
            DecisionResponse.Builder response = DecisionResponse.builder();
            double probability = ((FieldsInput) request.input()).fields().toString().contains("money") ? 0.9 : 0.1;
            request.questions().keySet().forEach(name -> response.answer(name, YesNoAnswer.from(probability)));
            return response.build();
        }
    }
}
