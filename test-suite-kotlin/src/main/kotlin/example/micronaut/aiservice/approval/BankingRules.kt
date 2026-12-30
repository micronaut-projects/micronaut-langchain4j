package example.micronaut.aiservice.approval

import dev.langchain4j.service.tool.policy.ToolCallApprover
import dev.langchain4j.service.tool.policy.ToolCallApproverDecision
import dev.langchain4j.service.tool.policy.ToolCallPolicy
import io.micronaut.context.annotation.Factory
import jakarta.inject.Named
import jakarta.inject.Singleton

@Factory
internal class BankingRules {

    @Singleton
    @Named("banking") // <1>
    fun policy(): ToolCallPolicy = ToolCallPolicy.requireApprovalFor("transferMoney")

    @Singleton
    @Named("banking")
    fun approver(): ToolCallApprover = // <2>
        ToolCallApprover.forEachToolCall { call, _ ->
            val amount = call.toolArgumentsAsMap()["amount"]
            if (amount is Number && amount.toDouble() <= 50) {
                ToolCallApproverDecision.approve()
            } else {
                ToolCallApproverDecision.escalate("Large transfer")
            }
        }
}
