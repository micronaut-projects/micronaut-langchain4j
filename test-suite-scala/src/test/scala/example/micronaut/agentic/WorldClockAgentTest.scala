package example.micronaut.agentic

import dev.langchain4j.agent.tool.{ToolExecutionRequest, ToolSpecification}
import dev.langchain4j.mcp.client.McpClient
import dev.langchain4j.service.tool.ToolExecutionResult
import io.micronaut.context.annotation.{Bean, Factory, Property, Requires}
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Named
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

import java.lang.reflect.Proxy

@Property(name = "spec.name", value = "WorldClockAgentTest")
@MicronautTest(startApplication = false, environments = Array("agentic-test"))
class WorldClockAgentTest:

  @Test
  def callsTheToolOfTheMcpServer(agent: WorldClockAgent): Unit =
    assertEquals("""current-time {"zone":"UTC"}""", agent.time("UTC").replaceAll("\\s*([{}:])\\s*", "$1").replace("time{", "time {"))

@Factory
@Requires(property = "spec.name", value = "WorldClockAgentTest")
class TimeServerFactory:

  // Answers with the name and the arguments of the tool
  @Bean
  @Named("time-server")
  def mcpClient(): McpClient =
    Proxy.newProxyInstance(classOf[McpClient].getClassLoader, Array(classOf[McpClient]), (proxy, method, args) =>
      method.getName match
        case "listTools" =>
          java.util.List.of(ToolSpecification.builder().name("current-time").description("Returns the time").build())
        case "executeTool" =>
          val request = args(0).asInstanceOf[ToolExecutionRequest]
          ToolExecutionResult.builder().resultText(s"${request.name()} ${request.arguments()}").build()
        case "key" | "toString" => "time-server"
        case "hashCode" => Int.box(1)
        case "equals" => Boolean.box(proxy eq args(0))
        case _ => null
    ).asInstanceOf[McpClient]
