package example.micronaut.aiservice.approval;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.tool.policy.ToolApprovalResponse;
import io.micronaut.langchain4j.annotation.AiService;

@AiService(named = "banking", tools = BankTools.class)
public interface BankingAssistant {

    Result<String> chat(@MemoryId String id, @UserMessage String message); // <1>

    Result<String> resume(@MemoryId String id, ToolApprovalResponse response); // <2>
}
