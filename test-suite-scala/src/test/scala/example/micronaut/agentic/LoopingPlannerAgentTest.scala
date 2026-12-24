package example.micronaut.agentic

import io.micronaut.context.annotation.Property
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.{Test, TestInstance}

@MicronautTest(startApplication = false, environments = Array("agentic-test"))
@Property(name = "spec.name", value = "LoopingPlannerAgentTest")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LoopingPlannerAgentTest:

  @Test
  def testDeclarativeLoop(agent: LoopingPlannerAgent, model: AgenticTestChatModel): Unit =
    assertEquals("agentic test response", agent.translatesInLoop("music and cooking"))
    assertEquals(3, model.calls.get())
