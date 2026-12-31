package example.micronaut.aiservice.approval;

import dev.langchain4j.agent.tool.Tool;
import jakarta.inject.Singleton;

@Singleton
public class BankTools {

    @Tool("Transfers money")
    public String transferMoney(double amount) {
        return "Transferred " + amount;
    }
}
