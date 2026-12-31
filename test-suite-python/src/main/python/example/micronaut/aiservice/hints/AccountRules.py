from dev.langchain4j.service.tool.policy import ToolCallPolicy
from jakarta.inject import Named, Singleton
from micronaut.context.annotation import Factory


@Factory
class AccountRules:

    @Singleton
    @Named("account")
    def policy(self) -> ToolCallPolicy:
        return ToolCallPolicy.requireApprovalForSideEffects()
