package example.micronaut.agentic;

import dev.langchain4j.agentic.a2a.A2AClientConfigurator;
import dev.langchain4j.agentic.a2a.A2AClientContext;
import io.micronaut.context.annotation.Requires;
import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;

import java.util.Map;

@Singleton
@Requires(property = "remote-agent.url")
public class RemoteAgentCredentials implements A2AClientConfigurator {

    private final String url;
    private final String token;

    public RemoteAgentCredentials(@Value("${remote-agent.url}") String url, @Value("${remote-agent.token}") String token) {
        this.url = url;
        this.token = token;
    }

    @Override
    public Map<String, String> agentCardHeaders(A2AClientContext context) { // <1>
        return credentials(context);
    }

    @Override
    public Map<String, String> messageHeaders(A2AClientContext context) { // <2>
        return credentials(context);
    }

    private Map<String, String> credentials(A2AClientContext context) {
        return url.equals(context.a2aServerUrl()) ? Map.of("Authorization", "Bearer " + token) : Map.of(); // <3>
    }
}
