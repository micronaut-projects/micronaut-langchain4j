package example.micronaut.aiservice.approval

import dev.langchain4j.service.MemoryId
import dev.langchain4j.service.Result
import dev.langchain4j.service.UserMessage
import dev.langchain4j.service.tool.policy.ToolApprovalResponse
import io.micronaut.langchain4j.annotation.AiService

@AiService(named = "banking", tools = [BankTools::class])
interface BankingAssistant {

    fun chat(@MemoryId id: String, @UserMessage message: String): Result<String> // <1>

    fun resume(@MemoryId id: String, response: ToolApprovalResponse): Result<String> // <2>
}
