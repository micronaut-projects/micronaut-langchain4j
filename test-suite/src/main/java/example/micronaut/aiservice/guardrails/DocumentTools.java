package example.micronaut.aiservice.guardrails;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.service.guardrail.ToolInputGuardrails;
import jakarta.inject.Singleton;

@Singleton
public class DocumentTools {

    @Tool("Reads a document")
    @ToolInputGuardrails(PathGuardrail.class) // <1>
    public String read(String path) {
        return "Content of " + path;
    }
}
