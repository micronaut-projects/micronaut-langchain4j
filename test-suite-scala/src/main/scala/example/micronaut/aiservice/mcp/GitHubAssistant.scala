package example.micronaut.aiservice.mcp

import io.micronaut.langchain4j.annotation.AiService

@AiService(mcpClients = Array("github")) // <1>
trait GitHubAssistant:

  def ask(question: String): String
