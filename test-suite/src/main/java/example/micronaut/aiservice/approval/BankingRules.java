package example.micronaut.aiservice.approval;

import dev.langchain4j.service.tool.policy.ToolCallApprover;
import dev.langchain4j.service.tool.policy.ToolCallApproverDecision;
import dev.langchain4j.service.tool.policy.ToolCallPolicy;
import io.micronaut.context.annotation.Factory;
import jakarta.inject.Named;
import jakarta.inject.Singleton;

@Factory
public class BankingRules {

    @Singleton
    @Named("banking") // <1>
    ToolCallPolicy policy() {
        return ToolCallPolicy.requireApprovalFor("transferMoney");
    }

    @Singleton
    @Named("banking")
    ToolCallApprover approver() { // <2>
        return ToolCallApprover.forEachToolCall((call, request) ->
            call.toolArgumentsAsMap().get("amount") instanceof Number amount && amount.doubleValue() <= 50
                ? ToolCallApproverDecision.approve()
                : ToolCallApproverDecision.escalate("Large transfer"));
    }
}
