from dev.langchain4j.guardrail import ToolInputGuardrail, ToolInputGuardrailRequest, ToolInputGuardrailResult
from jakarta.inject import Singleton
from java.nio.file import Path


@Singleton  # <1>
class PathGuardrail(ToolInputGuardrail):

    def validate(self, request: ToolInputGuardrailRequest) -> ToolInputGuardrailResult:
        path = Path.of(str(request.toolArgumentsAsMap().get("path"))).normalize()  # <2>
        if not path.startsWith("docs"):
            return self.failure("Only the files of docs can be read")  # <3>
        return self.success()
