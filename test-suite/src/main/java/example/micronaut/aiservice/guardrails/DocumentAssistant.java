package example.micronaut.aiservice.guardrails;

import io.micronaut.langchain4j.annotation.AiService;

@AiService(tools = DocumentTools.class)
public interface DocumentAssistant {

    String chat(String userMessage);
}
