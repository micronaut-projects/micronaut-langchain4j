import { Requires, Value } from "java:io.micronaut.context.annotation";
import { ModelAuthProvider, ModelAuthRequest } from "java:io.micronaut.langchain4j.http.client";
import { Singleton } from "java:jakarta.inject";

@Singleton
@Requires({ property: "ai-gateway.host" }) // <1>
export class GatewayAuthProvider implements ModelAuthProvider {

    constructor(@Value("${ai-gateway.host}") private readonly gatewayHost: string) {
    }

    authorization(request: ModelAuthRequest): string | null {
        if (this.gatewayHost !== request.uri().getHost()) {
            return null; // <2>
        }
        return `Bearer ${this.currentToken()}`; // <3>
    }

    private currentToken(): string {
        // for example a short-lived token of a secret manager, refreshed when it expires
        return process.env.AI_GATEWAY_TOKEN ?? "";
    }
}
