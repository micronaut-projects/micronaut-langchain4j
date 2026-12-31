package example.micronaut.aiservice.hints

import dev.langchain4j.service.tool.policy.ToolCallPolicy
import io.micronaut.context.annotation.Factory
import jakarta.inject.Named
import jakarta.inject.Singleton

@Factory
class AccountRules {

    @Singleton
    @Named("account")
    ToolCallPolicy policy() {
        ToolCallPolicy.requireApprovalForSideEffects()
    }
}
