from dev.langchain4j.agent.tool import Tool
from dev.langchain4j.service.guardrail import ToolInputGuardrails
from jakarta.inject import Singleton

from .PathGuardrail import PathGuardrail


@Singleton
class DocumentTools:

    @Tool("Reads a document")
    @ToolInputGuardrails([PathGuardrail])  # <1>
    def read(self, path: str) -> str:
        return "Content of " + path
