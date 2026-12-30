package io.micronaut.langchain4j.agentic.decision;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.declarative.SequenceAgent;
import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.decision.request.DecisionRequest;
import dev.langchain4j.model.decision.request.FieldsInput;
import dev.langchain4j.model.decision.request.TextInput;
import dev.langchain4j.model.decision.response.DecisionResponse;
import dev.langchain4j.model.decision.response.YesNoAnswer;
import dev.langchain4j.service.V;
import dev.langchain4j.service.decision.Decide;
import dev.langchain4j.service.decision.ThresholdContext;
import dev.langchain4j.service.decision.ThresholdProvider;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Requires;
import io.micronaut.langchain4j.agentic.AgenticServiceFactory;
import io.micronaut.langchain4j.agentic.AgenticServiceInfo;
import io.micronaut.langchain4j.agentic.annotation.AgenticService;
import jakarta.inject.Named;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The decision agents get their decision model, and the threshold provider named after them, from the bean context.
 */
class DecisionAgentTest {

    private static final String SPEC_NAME = "DecisionAgentTest";

    @Test
    void aDecisionAgentUsesTheDecisionModelBean() {
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME))) {
            RefundDetector detector = context.getBean(RefundDetector.class);
            assertTrue(detector.isRefund("I want my money back"));
            assertFalse(detector.isRefund("How do I log in?"));
        }
    }

    @Test
    void aDecisionAgentIsASubAgentOfAWorkflow() {
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME))) {
            assertTrue(context.getBean(RefundWorkflow.class).run("I want my money back"));
        }
    }

    @Test
    void theThresholdProviderNamedAfterTheAgentApplies() {
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "strict", "true"))) {
            assertFalse(context.getBean(RefundDetector.class).isRefund("I want my money back"));
        }
    }

    @Test
    void theNameOfTheServiceSelectsTheDecisionModel() {
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "named", "true"))) {
            assertTrue(context.getBean(Triage.class).isUrgent("Hello"));
            assertTrue(context.getBean(TriageWorkflow.class).run("Hello"));
        }
    }

    @Test
    void theNameGivenToTheFactoryPrecedesTheAnnotation() {
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "named", "true"))) {
            @SuppressWarnings({"unchecked", "rawtypes"})
            AgenticServiceInfo<Object> info = new AgenticServiceInfo(
                context.getBeanDefinition(Triage.class), Triage.class, "other", null, null);
            Triage triage = (Triage) context.getBean(AgenticServiceFactory.class).buildAgenticService(context, info);
            assertFalse(triage.isUrgent("Hello"));
        }
    }

    @Requires(property = "named", value = "true")
    @AgenticService(named = "triage")
    public interface Triage {
        @Agent(description = "Detects the urgent requests", outputKey = "urgent")
        @Decide("Is this urgent?")
        boolean isUrgent(@V("message") String message);
    }

    @Requires(property = "named", value = "true")
    @AgenticService
    public interface TriageWorkflow {
        @SequenceAgent(outputKey = "urgent", subAgents = Triage.class)
        boolean run(@V("message") String message);
    }

    @Factory
    @Requires(property = "named", value = "true")
    static class NamedModels {
        @Singleton
        @Named("triage")
        DecisionModel triage() {
            return always(0.9);
        }

        @Singleton
        @Named("other")
        DecisionModel other() {
            return always(0.1);
        }

        private static DecisionModel always(double probability) {
            return new DecisionModel() {
                @Override
                public DecisionResponse doDecide(DecisionRequest request) {
                    DecisionResponse.Builder response = DecisionResponse.builder();
                    request.questions().keySet().forEach(question -> response.answer(question, YesNoAnswer.from(probability)));
                    return response.build();
                }
            };
        }
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AgenticService
    public interface RefundDetector {
        @Agent(description = "Detects the refund requests", outputKey = "refund")
        @Decide("Is this a refund request?")
        boolean isRefund(@V("message") String message);
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AgenticService
    public interface RefundWorkflow {
        @SequenceAgent(outputKey = "refund", subAgents = RefundDetector.class)
        boolean run(@V("message") String message);
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class MoneyModel implements DecisionModel {
        @Override
        public DecisionResponse doDecide(DecisionRequest request) {
            String input = request.input() instanceof FieldsInput fields
                ? fields.fields().toString() : ((TextInput) request.input()).text();
            DecisionResponse.Builder response = DecisionResponse.builder();
            request.questions().keySet().forEach(question ->
                response.answer(question, YesNoAnswer.from(input.contains("money") ? 0.9 : 0.1)));
            return response.build();
        }
    }

    @Singleton
    @Named("decision-agent-test") // the id of the agent, derived from its type
    @Requires(property = "strict", value = "true")
    static class StrictThreshold implements ThresholdProvider {
        @Override
        public Double threshold(ThresholdContext context) {
            return 0.95;
        }
    }
}
