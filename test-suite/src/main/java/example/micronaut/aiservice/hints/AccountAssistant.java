package example.micronaut.aiservice.hints;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.tool.policy.ToolApprovalResponse;
import io.micronaut.langchain4j.annotation.AiService;

@AiService(named = "account", tools = AccountTools.class)
public interface AccountAssistant {

    Result<String> chat(@MemoryId String id, @UserMessage String message);

    Result<String> resume(@MemoryId String id, ToolApprovalResponse response);
}
