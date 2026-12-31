package example.micronaut.agentic

import dev.langchain4j.agentic.a2a.A2AClientConfigurator
import dev.langchain4j.agentic.a2a.A2AClientContext
import groovy.transform.CompileStatic
import io.micronaut.context.annotation.Requires
import io.micronaut.context.annotation.Value
import jakarta.inject.Singleton

@Singleton
@Requires(property = "remote-agent.url")
@CompileStatic
class RemoteAgentCredentials implements A2AClientConfigurator {

    private final String url
    private final String token

    RemoteAgentCredentials(@Value('${remote-agent.url}') String url, @Value('${remote-agent.token}') String token) {
        this.url = url
        this.token = token
    }

    @Override
    Map<String, String> agentCardHeaders(A2AClientContext context) { // <1>
        credentials(context)
    }

    @Override
    Map<String, String> messageHeaders(A2AClientContext context) { // <2>
        credentials(context)
    }

    private Map<String, String> credentials(A2AClientContext context) {
        url == context.a2aServerUrl() ? Map.of("Authorization", "Bearer " + token) : Map.<String, String>of() // <3>
    }
}
