package example.micronaut.aiservice.approval

import dev.langchain4j.agent.tool.Tool
import jakarta.inject.Singleton

@Singleton
class BankTools {

    @Tool("Transfers money")
    fun transferMoney(amount: Double): String = "Transferred $amount"
}
