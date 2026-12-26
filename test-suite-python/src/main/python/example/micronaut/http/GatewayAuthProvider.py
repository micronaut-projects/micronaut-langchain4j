from typing import Annotated

from java.lang import IllegalStateException, String
from micronaut.langchain4j.http.client import ModelAuthProvider, ModelAuthRequest
from jakarta.inject import Singleton
from micronaut.context.annotation import Requires, Value
from micronaut.context.env import Environment


@Singleton
@Requires(property="ai-gateway.host")  # <1>
class GatewayAuthProvider(ModelAuthProvider):

    def __init__(self, gateway_host: Annotated[str, Value("${ai-gateway.host}")],
                 environment: Environment):
        self.gateway_host = gateway_host
        self.environment = environment

    def authorization(self, request: ModelAuthRequest) -> str | None:
        uri = request.uri()
        origin = (uri.getScheme() or "").lower(), (uri.getAuthority() or "").lower()
        if origin != ("https", self.gateway_host.lower()):
            return None  # <2>
        return "Bearer " + self._current_token()  # <3>

    def _current_token(self) -> str:
        # for example a short-lived token of a secret manager, refreshed when it expires
        token = self.environment.getProperty("ai-gateway.token", String).orElse(None)
        if token is None or not token.strip():
            raise IllegalStateException("Set ai-gateway.token, for example with AI_GATEWAY_TOKEN")
        return token
