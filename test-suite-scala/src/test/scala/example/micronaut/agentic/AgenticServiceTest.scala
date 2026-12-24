package example.micronaut.agentic

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.{Test, TestInstance}

@MicronautTest(startApplication = false, environments = Array("agentic-test"))
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AgenticServiceTest:

  @Test
  def testAgenticGreeter(agent: GreeterAgent): Unit =
    val result = agent.greet("John")
    assertNotNull(result)
