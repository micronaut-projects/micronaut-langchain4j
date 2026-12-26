from typing import Annotated

from jakarta.inject import Inject
from java.lang import IllegalArgumentException, IllegalStateException
from java.net import URI
from java.util import Map
from micronaut.context.annotation import Property
from micronaut.context.env import Environment
from micronaut.langchain4j.http.client import ModelAuthRequest
from micronaut.test.extensions.junit5.annotation import MicronautTest
from org.junit.jupiter.api import Test

from example.micronaut.http.GatewayAuthProvider import GatewayAuthProvider


@Property(name="ai-gateway.host", value="gateway.example.com")
@Property(name="langchain4j.ollama.enabled", value="false")
@MicronautTest(startApplication=False)
class GatewayAuthProviderTest:
    provider: Annotated[GatewayAuthProvider, Inject]
    environment: Annotated[Environment, Inject]

    @Test
    @Property(name="ai-gateway.token", value="test-token")
    def authorizes_the_requests_of_the_gateway(self):
        assert self.provider.authorization(self._request("https://gateway.example.com/v1/chat")) == "Bearer test-token"
        assert self.provider.authorization(self._request("https://GATEWAY.example.com/v1/chat")) == "Bearer test-token"
        assert self.provider.authorization(self._request("https://gateway.example.com:443/v1/chat")) == "Bearer test-token"
        assert self.provider.authorization(self._request("https://example.com/v1/chat")) is None
        assert self.provider.authorization(self._request("http://gateway.example.com/v1/chat")) is None
        assert self.provider.authorization(self._request("https://gateway.example.com:8443/v1/chat")) is None

    @Test
    @Property(name="ai-gateway.token", value="")
    def requires_a_token_for_the_gateway(self):
        try:
            self.provider.authorization(self._request("https://gateway.example.com/v1/chat"))
        except IllegalStateException:
            return
        raise AssertionError("a request without a token was authorized")

    @Test
    @Property(name="ai-gateway.token", value="test-token")
    def authorizes_the_requests_to_the_port_of_the_gateway(self):
        provider = GatewayAuthProvider("gateway.example.com:8443", self.environment)
        assert provider.authorization(self._request("https://gateway.example.com:8443/v1/chat")) == "Bearer test-token"
        assert provider.authorization(self._request("https://gateway.example.com/v1/chat")) is None
        assert provider.authorization(self._request("https://gateway.example.com:443/v1/chat")) is None

    @Test
    def rejects_an_invalid_gateway_host(self):
        try:
            GatewayAuthProvider("ai_gateway", self.environment)
        except IllegalArgumentException:
            return
        raise AssertionError("an invalid gateway host was accepted")

    def _request(self, uri: str) -> ModelAuthRequest:
        return ModelAuthRequest("POST", URI.create(uri), Map.of())
