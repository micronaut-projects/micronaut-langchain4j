package example.micronaut.http;

import io.micronaut.context.annotation.Requires;
import io.micronaut.context.annotation.Value;
import io.micronaut.context.env.Environment;
import io.micronaut.langchain4j.http.client.ModelAuthProvider;
import io.micronaut.langchain4j.http.client.ModelAuthRequest;
import jakarta.inject.Singleton;
import org.jspecify.annotations.Nullable;

import java.net.URI;

@Singleton
@Requires(property = "ai-gateway.host") // <1>
public class GatewayAuthProvider implements ModelAuthProvider {

    private final URI gateway;
    private final Environment environment;

    public GatewayAuthProvider(@Value("${ai-gateway.host}") String gatewayHost, Environment environment) {
        this.gateway = URI.create("https://" + gatewayHost);
        if (gateway.getHost() == null) {
            throw new IllegalArgumentException("Invalid ai-gateway.host: " + gatewayHost);
        }
        this.environment = environment;
    }

    @Override
    public @Nullable String authorization(ModelAuthRequest request) {
        if (!isGateway(request.uri())) {
            return null; // <2>
        }
        return "Bearer " + currentToken(); // <3>
    }

    private boolean isGateway(URI uri) {
        return "https".equalsIgnoreCase(uri.getScheme())
            && gateway.getHost().equalsIgnoreCase(uri.getHost())
            && port(gateway) == port(uri);
    }

    private static int port(URI uri) {
        return uri.getPort() == -1 ? 443 : uri.getPort();
    }

    private String currentToken() {
        // for example a short-lived token of a secret manager, refreshed when it expires
        return environment.getProperty("ai-gateway.token", String.class)
            .filter(token -> !token.isBlank())
            .orElseThrow(() -> new IllegalStateException("Set ai-gateway.token, for example with AI_GATEWAY_TOKEN"));
    }
}
