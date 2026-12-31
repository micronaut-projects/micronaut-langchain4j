package example.micronaut.agentic

import dev.langchain4j.agentic.Agent
import dev.langchain4j.service.V
import dev.langchain4j.service.decision.Decide
import io.micronaut.langchain4j.agentic.annotation.AgenticService

@AgenticService
interface RefundAgent {

    @Agent(description = "Detects the refund requests", outputKey = "refund")
    @Decide("Is this a refund request?")
    fun isRefund(@V("message") message: String): Boolean
}
