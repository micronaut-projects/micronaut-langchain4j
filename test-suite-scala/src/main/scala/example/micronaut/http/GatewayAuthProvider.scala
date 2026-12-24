package example.micronaut.http

import io.micronaut.context.annotation.{Requires, Value}
import io.micronaut.langchain4j.http.client.{ModelAuthProvider, ModelAuthRequest}
import jakarta.inject.Singleton
import org.jspecify.annotations.Nullable

@Singleton
@Requires(property = "ai-gateway.host") // <1>
class GatewayAuthProvider(@Value("${ai-gateway.host}") gatewayHost: String) extends ModelAuthProvider:

  @Nullable
  override def authorization(request: ModelAuthRequest): String =
    if request.uri().getHost == gatewayHost then
      s"Bearer $currentToken" // <3>
    else
      null // <2>

  // for example a short-lived token of a secret manager, refreshed when it expires
  private def currentToken: String =
    sys.env.getOrElse("AI_GATEWAY_TOKEN", "")
