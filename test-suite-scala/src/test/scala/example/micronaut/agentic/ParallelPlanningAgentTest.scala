package example.micronaut.agentic

import dev.langchain4j.agentic.Agent
import dev.langchain4j.agentic.declarative.{Output, ParallelAgent, ParallelExecutor}
import dev.langchain4j.service.{UserMessage, V}
import io.micronaut.langchain4j.agentic.annotation.AgenticService
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.{Test, TestInstance}

import java.util.concurrent.{Executor, ForkJoinPool}
import scala.annotation.static

/**
 * Validates declarative ParallelAgent workflow wiring through @AgenticService.
 * Ensures Micronaut DI correctly builds the agentic system and executes the parallel plan.
 */
@MicronautTest(startApplication = false, environments = Array("agentic-test"))
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ParallelPlanningAgentTest:

  @Test
  def testDeclarativeParallel(agent: EveningPlanner): Unit =
    val plan = agent.plan("jazz", "romantic")
    assertEquals("Play: agentic test response | Menu: agentic test response", plan)

@AgenticService
trait MusicPlanner:

  @UserMessage(Array("""
    Choose a band which plays music in the {{style}} style.
    Answer with the name of the band only: no details, no explanation.
    """))
  @Agent(outputKey = "band")
  def suggestBand(@V("style") style: String): String

@AgenticService
trait DinnerPlanner:

  @UserMessage(Array("""
    Choose a menu for dinner for the following mood: {{mood}}
    Answer with the menu only: no details, no explanations.
    """))
  @Agent(outputKey = "menu")
  def suggestMenu(@V("mood") mood: String): String

/**
 * Demonstrates declarative ParallelAgent orchestration using Micronaut DI.
 */
@AgenticService(outputKey = "plan")
trait EveningPlanner:

  @ParallelAgent(
    subAgents = Array(
      classOf[MusicPlanner],
      classOf[DinnerPlanner]
    ),
    outputKey = "plan",
    name = "planEvening"
  )
  def plan(@V("style") style: String, @V("mood") mood: String): String

object EveningPlanner:

  // Use a shared executor for parallel execution
  @static
  @ParallelExecutor
  def executor(): Executor = ForkJoinPool.commonPool()

  // Aggregate the parallel outputs into a single "plan" string
  @static
  @Output
  def aggregate(@V("band") band: String, @V("menu") menu: String): String =
    val play = Option(band).map(_.trim).filter(_.nonEmpty).map(b => s"Play: $b")
    val eat = Option(menu).map(_.trim).filter(_.nonEmpty).map(m => s"Menu: $m")
    (play ++ eat).mkString(" | ")
