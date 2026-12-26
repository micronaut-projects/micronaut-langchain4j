from typing import Annotated

from java.lang import IllegalArgumentException, IllegalStateException, String
from java.net import URI
from micronaut.langchain4j.http.client import ModelAuthProvider, ModelAuthRequest
from jakarta.inject import Singleton
from micronaut.context.annotation import Requires, Value
from micronaut.context.env import Environment


@Singleton
@Requires(property="ai-gateway.host")  # <1>
class GatewayAuthProvider(ModelAuthProvider):

    def __init__(self, gateway_host: Annotated[str, Value("${ai-gateway.host}")],
                 environment: Environment):
        self.gateway = URI.create("https://" + gateway_host)
        if self.gateway.getHost() is None:
            raise IllegalArgumentException("Invalid ai-gateway.host: " + gateway_host)
        self.environment = environment

    def authorization(self, request: ModelAuthRequest) -> str | None:
        if self._origin(request.uri()) != self._origin(self.gateway):
            return None  # <2>
        return "Bearer " + self._current_token()  # <3>

    def _origin(self, uri: URI) -> tuple[str, str, int]:
        scheme = (uri.getScheme() or "").lower()
        port = 443 if scheme == "https" and uri.getPort() == -1 else uri.getPort()
        return scheme, (uri.getHost() or "").lower(), port

    def _current_token(self) -> str:
        # for example a short-lived token of a secret manager, refreshed when it expires
        token = self.environment.getProperty("ai-gateway.token", String).orElse(None)
        if token is None or not token.strip():
            raise IllegalStateException("Set ai-gateway.token, for example with AI_GATEWAY_TOKEN")
        return token
