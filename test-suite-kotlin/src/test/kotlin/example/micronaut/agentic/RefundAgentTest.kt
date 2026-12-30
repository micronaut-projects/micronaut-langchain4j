package example.micronaut.agentic

import dev.langchain4j.model.decision.DecisionModel
import dev.langchain4j.model.decision.request.DecisionRequest
import dev.langchain4j.model.decision.request.FieldsInput
import dev.langchain4j.model.decision.response.DecisionResponse
import dev.langchain4j.model.decision.response.YesNoAnswer
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@Property(name = "spec.name", value = "RefundAgentTest")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@Property(name = "langchain4j.open-ai.enabled", value = "false")
@MicronautTest(startApplication = false)
internal class RefundAgentTest {

    @Test
    fun detectsTheRefundRequests(agent: RefundAgent) {
        assertTrue(agent.isRefund("I want my money back"))
        assertFalse(agent.isRefund("How do I log in?"))
    }

    @Singleton
    @Requires(property = "spec.name", value = "RefundAgentTest")
    class MoneyDecisionModel : DecisionModel {

        override fun doDecide(request: DecisionRequest): DecisionResponse {
            val response = DecisionResponse.builder()
            val probability = if ((request.input() as FieldsInput).fields().toString().contains("money")) 0.9 else 0.1
            request.questions().keys.forEach { response.answer(it, YesNoAnswer.from(probability)) }
            return response.build()
        }
    }
}
