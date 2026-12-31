package example.micronaut.aiservice.hints;

import dev.langchain4j.service.tool.policy.ToolCallPolicy;
import io.micronaut.context.annotation.Factory;
import jakarta.inject.Named;
import jakarta.inject.Singleton;

@Factory
public class AccountRules {

    @Singleton
    @Named("account")
    ToolCallPolicy policy() {
        return ToolCallPolicy.requireApprovalForSideEffects();
    }
}
