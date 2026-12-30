package example.micronaut.aiservice.guardrails;

import dev.langchain4j.guardrail.ToolInputGuardrail;
import dev.langchain4j.guardrail.ToolInputGuardrailRequest;
import dev.langchain4j.guardrail.ToolInputGuardrailResult;
import jakarta.inject.Singleton;

import java.nio.file.Path;

@Singleton // <1>
public class PathGuardrail implements ToolInputGuardrail {

    @Override
    public ToolInputGuardrailResult validate(ToolInputGuardrailRequest request) {
        Path path = Path.of(String.valueOf(request.toolArgumentsAsMap().get("path"))).normalize(); // <2>
        if (!path.startsWith("docs")) {
            return failure("Only the files of docs can be read"); // <3>
        }
        return success();
    }
}
