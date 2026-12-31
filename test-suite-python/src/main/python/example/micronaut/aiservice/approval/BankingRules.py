from dev.langchain4j.service.tool.policy import ToolCallApprover, ToolCallApproverDecision, ToolCallPolicy
from jakarta.inject import Named, Singleton
from micronaut.context.annotation import Factory


@Factory
class BankingRules:

    @Singleton
    @Named("banking")  # <1>
    def policy(self) -> ToolCallPolicy:
        return ToolCallPolicy.requireApprovalFor("transferMoney")

    @Singleton
    @Named("banking")
    def approver(self) -> ToolCallApprover:  # <2>
        return ToolCallApprover.forEachToolCall(self._approve_small_transfers)

    def _approve_small_transfers(self, call, request) -> ToolCallApproverDecision:
        amount = call.toolArgumentsAsMap().get("amount")
        if isinstance(amount, (int, float)) and amount <= 50:
            return ToolCallApproverDecision.approve()
        return ToolCallApproverDecision.escalate("Large transfer")
