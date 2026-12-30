from typing import Annotated

from dev.langchain4j.agentic.a2a import A2AClientConfigurator, A2AClientContext
from jakarta.inject import Singleton
from java.util import Map
from micronaut.context.annotation import Requires, Value


@Singleton
@Requires(property="remote-agent.url")
class RemoteAgentCredentials(A2AClientConfigurator):

    def __init__(self, url: Annotated[str, Value("${remote-agent.url}")],
                 token: Annotated[str, Value("${remote-agent.token}")]):
        self.url = url
        self.token = token

    def agentCardHeaders(self, context: A2AClientContext) -> Map[str, str]:  # <1>
        return self._credentials(context)

    def messageHeaders(self, context: A2AClientContext) -> Map[str, str]:  # <2>
        return self._credentials(context)

    def _credentials(self, context: A2AClientContext) -> Map[str, str]:
        return Map.of("Authorization", "Bearer " + self.token) if context.a2aServerUrl() == self.url else Map.of()  # <3>
