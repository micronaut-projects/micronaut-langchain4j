package example.micronaut.agentic;

import dev.langchain4j.agentic.a2a.A2AClientContext;
import io.micronaut.context.annotation.Property;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Property(name = "remote-agent.url", value = "https://agent.example.com")
@Property(name = "remote-agent.token", value = "test-token")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@MicronautTest(startApplication = false)
class RemoteAgentCredentialsTest {

    @Test
    void onlyTheRemoteAgentReceivesTheToken(RemoteAgentCredentials credentials) {
        A2AClientContext remote = A2AClientContext.builder().a2aServerUrl("https://agent.example.com").build();
        assertEquals(Map.of("Authorization", "Bearer test-token"), credentials.agentCardHeaders(remote));
        assertEquals(Map.of("Authorization", "Bearer test-token"), credentials.messageHeaders(remote));

        A2AClientContext other = A2AClientContext.builder().a2aServerUrl("https://example.com").build();
        assertEquals(Map.of(), credentials.agentCardHeaders(other));
        assertEquals(Map.of(), credentials.messageHeaders(other));
    }
}
