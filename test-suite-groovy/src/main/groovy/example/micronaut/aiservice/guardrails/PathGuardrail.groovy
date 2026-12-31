package example.micronaut.aiservice.guardrails

import dev.langchain4j.guardrail.ToolInputGuardrail
import dev.langchain4j.guardrail.ToolInputGuardrailRequest
import dev.langchain4j.guardrail.ToolInputGuardrailResult
import groovy.transform.CompileStatic
import jakarta.inject.Singleton

import java.nio.file.Path

@Singleton // <1>
@CompileStatic
class PathGuardrail implements ToolInputGuardrail {

    @Override
    ToolInputGuardrailResult validate(ToolInputGuardrailRequest request) {
        Path path = Path.of(String.valueOf(request.toolArgumentsAsMap().get("path"))).normalize() // <2>
        if (!path.startsWith("docs")) {
            return failure("Only the files of docs can be read") // <3>
        }
        return success()
    }
}
