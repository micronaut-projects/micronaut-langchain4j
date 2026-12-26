package example.micronaut.http

import io.micronaut.context.annotation.{Requires, Value}
import io.micronaut.context.env.Environment
import io.micronaut.langchain4j.http.client.{ModelAuthProvider, ModelAuthRequest}
import jakarta.inject.Singleton
import org.jspecify.annotations.Nullable

@Singleton
@Requires(property = "ai-gateway.host") // <1>
class GatewayAuthProvider(
  @Value("${ai-gateway.host}") gatewayHost: String,
  environment: Environment
) extends ModelAuthProvider:

  @Nullable
  override def authorization(request: ModelAuthRequest): String =
    if gatewayHost.equalsIgnoreCase(request.uri().getHost) then
      s"Bearer $currentToken" // <3>
    else
      null // <2>

  // for example a short-lived token of a secret manager, refreshed when it expires
  private def currentToken: String =
    environment.getProperty("ai-gateway.token", classOf[String])
      .filter(!_.isBlank)
      .orElseThrow(() => IllegalStateException("Set ai-gateway.token, for example with AI_GATEWAY_TOKEN"))
