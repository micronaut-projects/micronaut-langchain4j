package example.micronaut.http

import io.micronaut.context.annotation.Property
import io.micronaut.context.env.Environment
import io.micronaut.langchain4j.http.client.ModelAuthRequest
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertEquals, assertNull, assertThrows}
import org.junit.jupiter.api.Test

import java.net.URI
import java.util.Map as JMap

@Property(name = "ai-gateway.host", value = "gateway.example.com")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@MicronautTest(startApplication = false)
class GatewayAuthProviderTest:

  @Test
  @Property(name = "ai-gateway.token", value = "test-token")
  def authorizesTheRequestsOfTheGateway(provider: GatewayAuthProvider): Unit =
    assertEquals("Bearer test-token", provider.authorization(request("https://gateway.example.com/v1/chat")))
    assertEquals("Bearer test-token", provider.authorization(request("https://GATEWAY.example.com/v1/chat")))
    assertEquals("Bearer test-token", provider.authorization(request("https://gateway.example.com:443/v1/chat")))
    assertNull(provider.authorization(request("https://example.com/v1/chat")))
    assertNull(provider.authorization(request("http://gateway.example.com/v1/chat")))
    assertNull(provider.authorization(request("https://gateway.example.com:8443/v1/chat")))

  @Test
  @Property(name = "ai-gateway.token", value = "")
  def requiresATokenForTheGateway(provider: GatewayAuthProvider): Unit =
    assertThrows(
      classOf[IllegalStateException],
      () => provider.authorization(request("https://gateway.example.com/v1/chat"))
    )

  @Test
  @Property(name = "ai-gateway.token", value = "test-token")
  def authorizesTheRequestsToThePortOfTheGateway(environment: Environment): Unit =
    val provider = GatewayAuthProvider("gateway.example.com:8443", environment)
    assertEquals("Bearer test-token", provider.authorization(request("https://gateway.example.com:8443/v1/chat")))
    assertNull(provider.authorization(request("https://gateway.example.com/v1/chat")))
    assertNull(provider.authorization(request("https://gateway.example.com:443/v1/chat")))

  @Test
  def rejectsAnInvalidGatewayHost(environment: Environment): Unit =
    assertThrows(classOf[IllegalArgumentException], () => GatewayAuthProvider("ai_gateway", environment))

  private def request(uri: String) = ModelAuthRequest("POST", URI.create(uri), JMap.of())
