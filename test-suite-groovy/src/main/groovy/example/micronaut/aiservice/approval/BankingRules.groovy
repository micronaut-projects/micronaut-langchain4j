package example.micronaut.aiservice.approval

import dev.langchain4j.service.tool.policy.ToolCallApprover
import dev.langchain4j.service.tool.policy.ToolCallApproverDecision
import dev.langchain4j.service.tool.policy.ToolCallPolicy
import io.micronaut.context.annotation.Factory
import jakarta.inject.Named
import jakarta.inject.Singleton

@Factory
class BankingRules {

    @Singleton
    @Named("banking") // <1>
    ToolCallPolicy policy() {
        ToolCallPolicy.requireApprovalFor("transferMoney")
    }

    @Singleton
    @Named("banking")
    ToolCallApprover approver() { // <2>
        ToolCallApprover.forEachToolCall { call, request ->
            def amount = call.toolArgumentsAsMap().get("amount")
            amount instanceof Number && amount <= 50
                ? ToolCallApproverDecision.approve()
                : ToolCallApproverDecision.escalate("Large transfer")
        }
    }
}
