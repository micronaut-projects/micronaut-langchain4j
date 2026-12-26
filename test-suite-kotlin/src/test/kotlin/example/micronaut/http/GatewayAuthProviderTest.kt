package example.micronaut.http

import io.micronaut.context.annotation.Property
import io.micronaut.context.env.Environment
import io.micronaut.langchain4j.http.client.ModelAuthRequest
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.net.URI

@Property(name = "ai-gateway.host", value = "gateway.example.com")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@MicronautTest(startApplication = false)
class GatewayAuthProviderTest {

    @Test
    @Property(name = "ai-gateway.token", value = "test-token")
    fun authorizesTheRequestsOfTheGateway(provider: GatewayAuthProvider) {
        assertEquals("Bearer test-token", provider.authorization(request("https://gateway.example.com/v1/chat")))
        assertEquals("Bearer test-token", provider.authorization(request("https://GATEWAY.example.com/v1/chat")))
        assertEquals("Bearer test-token", provider.authorization(request("https://gateway.example.com:443/v1/chat")))
        assertNull(provider.authorization(request("https://example.com/v1/chat")))
        assertNull(provider.authorization(request("http://gateway.example.com/v1/chat")))
        assertNull(provider.authorization(request("https://gateway.example.com:8443/v1/chat")))
    }

    @Test
    @Property(name = "ai-gateway.token", value = "")
    fun requiresATokenForTheGateway(provider: GatewayAuthProvider) {
        val request = request("https://gateway.example.com/v1/chat")
        assertThrows(IllegalStateException::class.java) { provider.authorization(request) }
    }

    @Test
    @Property(name = "ai-gateway.token", value = "test-token")
    fun authorizesTheRequestsToThePortOfTheGateway(environment: Environment) {
        val provider = GatewayAuthProvider("gateway.example.com:8443", environment)
        assertEquals("Bearer test-token", provider.authorization(request("https://gateway.example.com:8443/v1/chat")))
        assertNull(provider.authorization(request("https://gateway.example.com/v1/chat")))
        assertNull(provider.authorization(request("https://gateway.example.com:443/v1/chat")))
    }

    @Test
    fun rejectsAnInvalidGatewayHost(environment: Environment) {
        assertThrows(IllegalArgumentException::class.java) { GatewayAuthProvider("ai_gateway", environment) }
    }

    private fun request(uri: String) = ModelAuthRequest("POST", URI.create(uri), mapOf())
}
