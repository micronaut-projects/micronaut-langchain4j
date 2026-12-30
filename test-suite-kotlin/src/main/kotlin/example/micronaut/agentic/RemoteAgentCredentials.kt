package example.micronaut.agentic

import dev.langchain4j.agentic.a2a.A2AClientConfigurator
import dev.langchain4j.agentic.a2a.A2AClientContext
import io.micronaut.context.annotation.Requires
import io.micronaut.context.annotation.Value
import jakarta.inject.Singleton

@Singleton
@Requires(property = "remote-agent.url")
class RemoteAgentCredentials(
    @Value("\${remote-agent.url}") private val url: String,
    @Value("\${remote-agent.token}") private val token: String
) : A2AClientConfigurator {

    override fun agentCardHeaders(context: A2AClientContext): Map<String, String> = credentials(context) // <1>

    override fun messageHeaders(context: A2AClientContext): Map<String, String> = credentials(context) // <2>

    private fun credentials(context: A2AClientContext): Map<String, String> =
        if (url == context.a2aServerUrl()) mapOf("Authorization" to "Bearer $token") else mapOf() // <3>
}
