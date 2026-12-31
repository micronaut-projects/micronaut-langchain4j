from dev.langchain4j.agent.tool import Tool
from jakarta.inject import Singleton


@Singleton
class BankTools:

    @Tool("Transfers money")
    def transferMoney(self, amount: float) -> str:
        return f"Transferred {amount}"
