import { Requires, Value } from "java:io.micronaut.context.annotation";
import { Environment } from "java:io.micronaut.context.env";
import { ModelAuthProvider, ModelAuthRequest } from "java:io.micronaut.langchain4j.http.client";
import { Singleton } from "java:jakarta.inject";
import { IllegalArgumentException, IllegalStateException, String as JavaString } from "java:java.lang";
import { URI } from "java:java.net";

@Singleton
@Requires({ property: "ai-gateway.host" }) // <1>
export class GatewayAuthProvider implements ModelAuthProvider {

    private readonly gateway: URI;

    constructor(@Value("${ai-gateway.host}") gatewayHost: string,
                private readonly environment: Environment) {
        this.gateway = URI.create(`https://${gatewayHost}`);
        if (this.gateway.getHost() === null) {
            throw new IllegalArgumentException(`Invalid ai-gateway.host: ${gatewayHost}`);
        }
    }

    authorization(request: ModelAuthRequest): string | null {
        if (!this.isGateway(request.uri())) {
            return null; // <2>
        }
        return `Bearer ${this.currentToken()}`; // <3>
    }

    private isGateway(uri: URI): boolean {
        return uri.getScheme()?.toLowerCase() === "https"
            && uri.getHost()?.toLowerCase() === this.gateway.getHost()?.toLowerCase()
            && this.port(uri) === this.port(this.gateway);
    }

    private port(uri: URI): number {
        return uri.getPort() === -1 ? 443 : uri.getPort();
    }

    private currentToken(): string {
        // for example a short-lived token of a secret manager, refreshed when it expires
        const token = this.environment.getProperty("ai-gateway.token", JavaString).orElse(null);
        if (!token?.trim()) {
            throw new IllegalStateException("Set ai-gateway.token, for example with AI_GATEWAY_TOKEN");
        }
        return token;
    }
}
