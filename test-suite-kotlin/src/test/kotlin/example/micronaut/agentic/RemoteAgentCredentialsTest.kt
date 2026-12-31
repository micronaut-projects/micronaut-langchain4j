package example.micronaut.agentic

import dev.langchain4j.agentic.a2a.A2AClientContext
import io.micronaut.context.annotation.Property
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@Property(name = "remote-agent.url", value = "https://agent.example.com")
@Property(name = "remote-agent.token", value = "test-token")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@MicronautTest(startApplication = false)
internal class RemoteAgentCredentialsTest {

    @Test
    fun onlyTheRemoteAgentReceivesTheToken(credentials: RemoteAgentCredentials) {
        val remote = A2AClientContext.builder().a2aServerUrl("https://agent.example.com").build()
        assertEquals(mapOf("Authorization" to "Bearer test-token"), credentials.agentCardHeaders(remote))
        assertEquals(mapOf("Authorization" to "Bearer test-token"), credentials.messageHeaders(remote))

        val other = A2AClientContext.builder().a2aServerUrl("https://example.com").build()
        assertEquals(mapOf<String, String>(), credentials.agentCardHeaders(other))
        assertEquals(mapOf<String, String>(), credentials.messageHeaders(other))
    }
}
