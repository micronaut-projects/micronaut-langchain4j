package example.micronaut.http

import io.micronaut.context.annotation.Requires
import io.micronaut.context.annotation.Value
import io.micronaut.context.env.Environment
import io.micronaut.langchain4j.http.client.ModelAuthProvider
import io.micronaut.langchain4j.http.client.ModelAuthRequest
import jakarta.inject.Singleton
import java.net.URI

@Singleton
@Requires(property = "ai-gateway.host") // <1>
class GatewayAuthProvider(
    @Value("\${ai-gateway.host}") gatewayHost: String,
    private val environment: Environment
) : ModelAuthProvider {

    private val gateway = URI.create("https://$gatewayHost").also {
        requireNotNull(it.host) { "Invalid ai-gateway.host: $gatewayHost" }
    }

    override fun authorization(request: ModelAuthRequest): String? {
        if (!isGateway(request.uri())) {
            return null // <2>
        }
        return "Bearer ${currentToken()}" // <3>
    }

    private fun isGateway(uri: URI): Boolean =
        "https".equals(uri.scheme, ignoreCase = true) &&
            gateway.host.equals(uri.host, ignoreCase = true) &&
            port(gateway) == port(uri)

    private fun port(uri: URI): Int = if (uri.port == -1) 443 else uri.port

    private fun currentToken(): String =
        // for example a short-lived token of a secret manager, refreshed when it expires
        environment.getProperty("ai-gateway.token", String::class.java)
            .filter { it.isNotBlank() }
            .orElseThrow { IllegalStateException("Set ai-gateway.token, for example with AI_GATEWAY_TOKEN") }
}
