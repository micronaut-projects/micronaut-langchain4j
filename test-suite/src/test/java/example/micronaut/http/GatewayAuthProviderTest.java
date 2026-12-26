package example.micronaut.http;

import io.micronaut.context.annotation.Property;
import io.micronaut.context.env.Environment;
import io.micronaut.langchain4j.http.client.ModelAuthRequest;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Property(name = "ai-gateway.host", value = "gateway.example.com")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@MicronautTest(startApplication = false)
class GatewayAuthProviderTest {

    @Test
    @Property(name = "ai-gateway.token", value = "test-token")
    void authorizesTheRequestsOfTheGateway(GatewayAuthProvider provider) {
        assertEquals("Bearer test-token", provider.authorization(request("https://gateway.example.com/v1/chat")));
        assertEquals("Bearer test-token", provider.authorization(request("https://GATEWAY.example.com/v1/chat")));
        assertEquals("Bearer test-token", provider.authorization(request("https://gateway.example.com:443/v1/chat")));
        assertNull(provider.authorization(request("https://example.com/v1/chat")));
        assertNull(provider.authorization(request("http://gateway.example.com/v1/chat")));
        assertNull(provider.authorization(request("https://gateway.example.com:8443/v1/chat")));
    }

    @Test
    @Property(name = "ai-gateway.token", value = "")
    void requiresATokenForTheGateway(GatewayAuthProvider provider) {
        ModelAuthRequest request = request("https://gateway.example.com/v1/chat");
        assertThrows(IllegalStateException.class, () -> provider.authorization(request));
    }

    @Test
    @Property(name = "ai-gateway.token", value = "test-token")
    void authorizesTheRequestsToThePortOfTheGateway(Environment environment) {
        GatewayAuthProvider provider = new GatewayAuthProvider("gateway.example.com:8443", environment);
        assertEquals("Bearer test-token", provider.authorization(request("https://gateway.example.com:8443/v1/chat")));
        assertNull(provider.authorization(request("https://gateway.example.com/v1/chat")));
        assertNull(provider.authorization(request("https://gateway.example.com:443/v1/chat")));
    }

    @Test
    void rejectsAnInvalidGatewayHost(Environment environment) {
        assertThrows(IllegalArgumentException.class, () -> new GatewayAuthProvider("ai_gateway", environment));
    }

    private static ModelAuthRequest request(String uri) {
        return new ModelAuthRequest("POST", URI.create(uri), Map.of());
    }
}
