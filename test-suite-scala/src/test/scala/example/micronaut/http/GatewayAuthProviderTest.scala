package example.micronaut.http

import io.micronaut.context.annotation.Property
import io.micronaut.langchain4j.http.client.ModelAuthRequest
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertNull, assertTrue}
import org.junit.jupiter.api.Test

import java.net.URI
import java.util.Map as JMap

@Property(name = "ai-gateway.host", value = "gateway.example.com")
@Property(name = "langchain4j.ollama.enabled", value = "false")
@MicronautTest(startApplication = false)
class GatewayAuthProviderTest:

  @Test
  def authorizesTheRequestsOfTheGateway(provider: GatewayAuthProvider): Unit =
    assertTrue(provider.authorization(request("https://gateway.example.com/v1/chat")).startsWith("Bearer "))
    assertNull(provider.authorization(request("https://example.com/v1/chat")))

  private def request(uri: String) = ModelAuthRequest("POST", URI.create(uri), JMap.of())
