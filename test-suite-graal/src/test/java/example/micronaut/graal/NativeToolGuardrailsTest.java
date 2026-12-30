package example.micronaut.graal;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.guardrail.ToolInputGuardrail;
import dev.langchain4j.guardrail.ToolInputGuardrailRequest;
import dev.langchain4j.guardrail.ToolInputGuardrailResult;
import dev.langchain4j.service.guardrail.ToolInputGuardrails;
import io.micronaut.langchain4j.annotation.AiService;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The guardrails that a tool inherits from the method it overrides apply in a native image.
 */
@MicronautTest(startApplication = false)
class NativeToolGuardrailsTest {

    @Inject
    ArchiveBot bot;

    @Test
    void inheritedGuardrails() {
        assertEquals("tool:not allowed", bot.ask("Delete the privacy document"));
    }

    @AiService(tools = ArchiveTools.class)
    public interface ArchiveBot {
        String ask(String question);
    }

    public interface Archive {
        @ToolInputGuardrails(DenyAll.class)
        String delete(String document);
    }

    @Singleton
    public static class ArchiveTools implements Archive {
        @Tool("Deletes a document")
        @Override
        public String delete(String document) {
            return "deleted " + document;
        }
    }

    @Singleton
    public static class DenyAll implements ToolInputGuardrail {
        @Override
        public ToolInputGuardrailResult validate(ToolInputGuardrailRequest request) {
            return failure("not allowed");
        }
    }
}
