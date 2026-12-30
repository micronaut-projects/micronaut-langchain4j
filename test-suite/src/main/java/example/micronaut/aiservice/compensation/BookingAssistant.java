package example.micronaut.aiservice.compensation;

import io.micronaut.langchain4j.annotation.AiService;

@AiService(named = "booking", tools = BookingTools.class)
public interface BookingAssistant {

    String chat(String userMessage);
}
