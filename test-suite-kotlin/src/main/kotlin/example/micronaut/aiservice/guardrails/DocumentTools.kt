package example.micronaut.aiservice.guardrails

import dev.langchain4j.agent.tool.Tool
import dev.langchain4j.service.guardrail.ToolInputGuardrails
import jakarta.inject.Singleton

@Singleton
class DocumentTools {

    @Tool("Reads a document")
    @ToolInputGuardrails(PathGuardrail::class) // <1>
    fun read(path: String): String = "Content of $path"
}
