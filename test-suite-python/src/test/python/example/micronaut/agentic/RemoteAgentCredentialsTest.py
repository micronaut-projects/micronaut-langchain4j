from typing import Annotated

from dev.langchain4j.agentic.a2a import A2AClientConfigurator, A2AClientContext
from jakarta.inject import Inject
from micronaut.context.annotation import Property
from micronaut.test.extensions.junit5.annotation import MicronautTest
from org.junit.jupiter.api import Test


@Property(name="remote-agent.url", value="https://agent.example.com")
@Property(name="remote-agent.token", value="test-token")
@Property(name="langchain4j.ollama.enabled", value="false")
@MicronautTest(startApplication=False)
class RemoteAgentCredentialsTest:
    # through the Java interface, as LangChain4j calls it
    credentials: Annotated[A2AClientConfigurator, Inject]

    @Test
    def only_the_remote_agent_receives_the_token(self):
        remote = A2AClientContext.builder().a2aServerUrl("https://agent.example.com").build()
        assert self.credentials.agentCardHeaders(remote).get("Authorization") == "Bearer test-token"
        assert self.credentials.messageHeaders(remote).get("Authorization") == "Bearer test-token"

        other = A2AClientContext.builder().a2aServerUrl("https://example.com").build()
        assert self.credentials.agentCardHeaders(other).isEmpty()
        assert self.credentials.messageHeaders(other).isEmpty()
