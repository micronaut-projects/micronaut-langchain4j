import { Requires, Value } from "java:io.micronaut.context.annotation";
import { Environment } from "java:io.micronaut.context.env";
import { ModelAuthProvider, ModelAuthRequest } from "java:io.micronaut.langchain4j.http.client";
import { Singleton } from "java:jakarta.inject";
import { IllegalStateException, String as JavaString } from "java:java.lang";

@Singleton
@Requires({ property: "ai-gateway.host" }) // <1>
export class GatewayAuthProvider implements ModelAuthProvider {

    constructor(@Value("${ai-gateway.host}") private readonly gatewayHost: string,
                private readonly environment: Environment) {
    }

    authorization(request: ModelAuthRequest): string | null {
        if (this.gatewayHost !== request.uri().getHost()) {
            return null; // <2>
        }
        return `Bearer ${this.currentToken()}`; // <3>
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
