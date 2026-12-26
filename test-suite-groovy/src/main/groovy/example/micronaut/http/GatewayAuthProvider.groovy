package example.micronaut.http

import io.micronaut.context.annotation.Requires
import io.micronaut.context.annotation.Value
import io.micronaut.context.env.Environment
import io.micronaut.langchain4j.http.client.ModelAuthProvider
import io.micronaut.langchain4j.http.client.ModelAuthRequest
import jakarta.inject.Singleton

@Singleton
@Requires(property = "ai-gateway.host") // <1>
class GatewayAuthProvider implements ModelAuthProvider {

    private final String gatewayHost
    private final Environment environment

    GatewayAuthProvider(@Value('${ai-gateway.host}') String gatewayHost, Environment environment) {
        this.gatewayHost = gatewayHost
        this.environment = environment
    }

    @Override
    String authorization(ModelAuthRequest request) {
        URI uri = request.uri()
        if (!"https".equalsIgnoreCase(uri.scheme) || !gatewayHost.equalsIgnoreCase(uri.authority)) {
            return null // <2>
        }
        "Bearer ${currentToken()}" // <3>
    }

    private String currentToken() {
        // for example a short-lived token of a secret manager, refreshed when it expires
        environment.getProperty("ai-gateway.token", String)
            .filter { token -> !token.isBlank() }
            .orElseThrow { new IllegalStateException("Set ai-gateway.token, for example with AI_GATEWAY_TOKEN") }
    }
}
