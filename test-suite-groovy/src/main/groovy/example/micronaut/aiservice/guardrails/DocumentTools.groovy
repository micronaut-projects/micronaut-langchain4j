package example.micronaut.aiservice.guardrails

import dev.langchain4j.agent.tool.Tool
import dev.langchain4j.service.guardrail.ToolInputGuardrails
import groovy.transform.CompileStatic
import jakarta.inject.Singleton

@Singleton
@CompileStatic
class DocumentTools {

    @Tool("Reads a document")
    @ToolInputGuardrails(PathGuardrail) // <1>
    String read(String path) {
        return "Content of " + path
    }
}
