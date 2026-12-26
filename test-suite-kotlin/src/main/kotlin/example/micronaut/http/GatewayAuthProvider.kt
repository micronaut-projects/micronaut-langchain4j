package example.micronaut.http

import io.micronaut.context.annotation.Requires
import io.micronaut.context.annotation.Value
import io.micronaut.context.env.Environment
import io.micronaut.langchain4j.http.client.ModelAuthProvider
import io.micronaut.langchain4j.http.client.ModelAuthRequest
import jakarta.inject.Singleton

@Singleton
@Requires(property = "ai-gateway.host") // <1>
class GatewayAuthProvider(
    @Value("\${ai-gateway.host}") private val gatewayHost: String,
    private val environment: Environment
) : ModelAuthProvider {

    override fun authorization(request: ModelAuthRequest): String? {
        val uri = request.uri()
        if (!"https".equals(uri.scheme, ignoreCase = true) || !gatewayHost.equals(uri.authority, ignoreCase = true)) {
            return null // <2>
        }
        return "Bearer ${currentToken()}" // <3>
    }

    private fun currentToken(): String =
        // for example a short-lived token of a secret manager, refreshed when it expires
        environment.getProperty("ai-gateway.token", String::class.java)
            .filter { it.isNotBlank() }
            .orElseThrow { IllegalStateException("Set ai-gateway.token, for example with AI_GATEWAY_TOKEN") }
}
