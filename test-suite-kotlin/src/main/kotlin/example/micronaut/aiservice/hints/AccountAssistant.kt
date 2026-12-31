package example.micronaut.aiservice.hints

import dev.langchain4j.service.MemoryId
import dev.langchain4j.service.Result
import dev.langchain4j.service.UserMessage
import dev.langchain4j.service.tool.policy.ToolApprovalResponse
import io.micronaut.langchain4j.annotation.AiService

@AiService(named = "account", tools = [AccountTools::class])
interface AccountAssistant {

    fun chat(@MemoryId id: String, @UserMessage message: String): Result<String>

    fun resume(@MemoryId id: String, response: ToolApprovalResponse): Result<String>
}
