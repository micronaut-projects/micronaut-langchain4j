package example.micronaut.http

import io.micronaut.context.annotation.{Requires, Value}
import io.micronaut.context.env.Environment
import io.micronaut.langchain4j.http.client.{ModelAuthProvider, ModelAuthRequest}
import jakarta.inject.Singleton
import org.jspecify.annotations.Nullable

import java.net.URI

@Singleton
@Requires(property = "ai-gateway.host") // <1>
class GatewayAuthProvider(
  @Value("${ai-gateway.host}") gatewayHost: String,
  environment: Environment
) extends ModelAuthProvider:

  private val gateway = URI.create(s"https://$gatewayHost")
  if gateway.getHost == null then
    throw IllegalArgumentException(s"Invalid ai-gateway.host: $gatewayHost")

  @Nullable
  override def authorization(request: ModelAuthRequest): String =
    if !isGateway(request.uri()) then
      null // <2>
    else
      s"Bearer $currentToken" // <3>

  private def isGateway(uri: URI): Boolean =
    "https".equalsIgnoreCase(uri.getScheme)
      && gateway.getHost.equalsIgnoreCase(uri.getHost)
      && port(gateway) == port(uri)

  private def port(uri: URI): Int =
    if uri.getPort == -1 then 443 else uri.getPort

  // for example a short-lived token of a secret manager, refreshed when it expires
  private def currentToken: String =
    environment.getProperty("ai-gateway.token", classOf[String])
      .filter(!_.isBlank)
      .orElseThrow(() => IllegalStateException("Set ai-gateway.token, for example with AI_GATEWAY_TOKEN"))
