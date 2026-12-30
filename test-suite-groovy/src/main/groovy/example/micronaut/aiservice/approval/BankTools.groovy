package example.micronaut.aiservice.approval

import dev.langchain4j.agent.tool.Tool
import groovy.transform.CompileStatic
import jakarta.inject.Singleton

@Singleton
@CompileStatic
class BankTools {

    @Tool("Transfers money")
    String transferMoney(double amount) {
        return "Transferred " + amount
    }
}
