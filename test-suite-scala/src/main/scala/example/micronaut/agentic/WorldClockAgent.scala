package example.micronaut.agentic

import dev.langchain4j.agentic.declarative.{McpClientAgent, McpClientSupplier, SequenceAgent}
import dev.langchain4j.mcp.client.McpClient
import dev.langchain4j.service.V
import io.micronaut.context.annotation.Requires
import io.micronaut.langchain4j.agentic.annotation.AgenticService
import jakarta.inject.Named

import scala.annotation.static

/**
 * A workflow whose sub-agent calls a tool of an MCP server through a Micronaut MCP client bean.
 */
@Requires(beans = Array(classOf[McpClient]))
@AgenticService
trait WorldClockAgent:

  @SequenceAgent(outputKey = "time", subAgents = Array(classOf[CurrentTimeAgent]))
  def time(@V("zone") zone: String): String

trait CurrentTimeAgent:

  @McpClientAgent(toolName = "current-time", outputKey = "time") // <1>
  def currentTime(@V("zone") zone: String): String

object CurrentTimeAgent:

  @static
  @McpClientSupplier
  def mcpClient(@Named("time-server") mcpClient: McpClient): McpClient = mcpClient // <2>
