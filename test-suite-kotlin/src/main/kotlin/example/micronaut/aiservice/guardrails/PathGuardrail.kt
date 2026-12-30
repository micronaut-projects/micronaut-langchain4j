package example.micronaut.aiservice.guardrails

import dev.langchain4j.guardrail.ToolInputGuardrail
import dev.langchain4j.guardrail.ToolInputGuardrailRequest
import dev.langchain4j.guardrail.ToolInputGuardrailResult
import jakarta.inject.Singleton
import java.nio.file.Path

@Singleton // <1>
class PathGuardrail : ToolInputGuardrail {

    override fun validate(request: ToolInputGuardrailRequest): ToolInputGuardrailResult {
        val path = Path.of(request.toolArgumentsAsMap()["path"].toString()).normalize() // <2>
        if (!path.startsWith("docs")) {
            return failure("Only the files of docs can be read") // <3>
        }
        return success()
    }
}
