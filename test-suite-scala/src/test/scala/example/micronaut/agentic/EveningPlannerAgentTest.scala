package example.micronaut.agentic

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.{Test, TestInstance}

@MicronautTest(startApplication = false, environments = Array("agentic-test"))
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EveningPlannerAgentTest:

  @Test
  def testDeclarativeSequence(agent: EveningPlannerAgent): Unit =
    assertEquals("agentic test response", agent.plan("music and cooking"))
