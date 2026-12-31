package example.micronaut.aiservice.hints

import dev.langchain4j.agent.tool.Tool
import dev.langchain4j.agent.tool.ToolHint
import jakarta.inject.Singleton

@Singleton
class AccountTools {

    @Tool(description = "Returns the balance of the account", hints = [ToolHint.READ_ONLY, ToolHint.CLOSED_WORLD]) // <1>
    fun balance(): String = "The balance is 42"

    @Tool(description = "Adds a note to the account", hints = [ToolHint.NON_DESTRUCTIVE, ToolHint.CLOSED_WORLD]) // <2>
    fun addNote(note: String): String = "Added $note"

    @Tool("Closes the account") // <3>
    fun close(): String = "The account is closed"
}
