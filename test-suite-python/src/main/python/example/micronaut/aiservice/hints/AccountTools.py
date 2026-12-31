from dev.langchain4j.agent.tool import Tool, ToolHint
from jakarta.inject import Singleton


@Singleton
class AccountTools:

    @Tool(description="Returns the balance of the account", hints=[ToolHint.READ_ONLY, ToolHint.CLOSED_WORLD])  # <1>
    def balance(self) -> str:
        return "The balance is 42"

    @Tool(description="Adds a note to the account", hints=[ToolHint.NON_DESTRUCTIVE, ToolHint.CLOSED_WORLD])  # <2>
    def addNote(self, note: str) -> str:
        return "Added " + note

    @Tool("Closes the account")  # <3>
    def close(self) -> str:
        return "The account is closed"
