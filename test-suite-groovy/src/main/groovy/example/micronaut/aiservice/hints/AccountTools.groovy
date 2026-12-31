package example.micronaut.aiservice.hints

import dev.langchain4j.agent.tool.Tool
import dev.langchain4j.agent.tool.ToolHint
import groovy.transform.CompileStatic
import jakarta.inject.Singleton

@Singleton
@CompileStatic
class AccountTools {

    @Tool(description = "Returns the balance of the account", hints = [ToolHint.READ_ONLY, ToolHint.CLOSED_WORLD]) // <1>
    String balance() {
        return "The balance is 42"
    }

    @Tool(description = "Adds a note to the account", hints = [ToolHint.NON_DESTRUCTIVE, ToolHint.CLOSED_WORLD]) // <2>
    String addNote(String note) {
        return "Added " + note
    }

    @Tool("Closes the account") // <3>
    String close() {
        return "The account is closed"
    }
}
