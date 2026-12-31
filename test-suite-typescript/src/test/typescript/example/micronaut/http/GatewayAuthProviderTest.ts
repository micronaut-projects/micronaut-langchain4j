import { Property } from "java:io.micronaut.context.annotation";
import { Environment } from "java:io.micronaut.context.env";
import { ModelAuthRequest } from "java:io.micronaut.langchain4j.http.client";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { IllegalArgumentException, IllegalStateException } from "java:java.lang";
import { URI } from "java:java.net";
import { Map as JavaMap } from "java:java.util";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { GatewayAuthProvider } from "./GatewayAuthProvider";

@Property({ name: "ai-gateway.host", value: "gateway.example.com" })
@Property({ name: "langchain4j.ollama.enabled", value: "false" })
@MicronautTest({ startApplication: false })
export class GatewayAuthProviderTest {

    @Test
    @Property({ name: "ai-gateway.token", value: "test-token" })
    authorizesTheRequestsOfTheGateway(provider: GatewayAuthProvider): void {
        Assertions.assertEquals("Bearer test-token", provider.authorization(this.request("https://gateway.example.com/v1/chat")));
        Assertions.assertEquals("Bearer test-token", provider.authorization(this.request("https://GATEWAY.example.com/v1/chat")));
        Assertions.assertEquals("Bearer test-token", provider.authorization(this.request("https://gateway.example.com:443/v1/chat")));
        Assertions.assertNull(provider.authorization(this.request("https://example.com/v1/chat")));
        Assertions.assertNull(provider.authorization(this.request("http://gateway.example.com/v1/chat")));
        Assertions.assertNull(provider.authorization(this.request("https://gateway.example.com:8443/v1/chat")));
    }

    @Test
    @Property({ name: "ai-gateway.token", value: "" })
    requiresATokenForTheGateway(provider: GatewayAuthProvider): void {
        const request = this.request("https://gateway.example.com/v1/chat");
        Assertions.assertThrows(IllegalStateException, () => provider.authorization(request));
    }

    @Test
    @Property({ name: "ai-gateway.token", value: "test-token" })
    authorizesTheRequestsToThePortOfTheGateway(environment: Environment): void {
        const provider = new GatewayAuthProvider("gateway.example.com:8443", environment);
        Assertions.assertEquals("Bearer test-token", provider.authorization(this.request("https://gateway.example.com:8443/v1/chat")));
        Assertions.assertNull(provider.authorization(this.request("https://gateway.example.com/v1/chat")));
        Assertions.assertNull(provider.authorization(this.request("https://gateway.example.com:443/v1/chat")));
    }

    @Test
    rejectsAnInvalidGatewayHost(environment: Environment): void {
        Assertions.assertThrows(IllegalArgumentException, () => new GatewayAuthProvider("ai_gateway", environment));
    }

    private request(uri: string): ModelAuthRequest {
        return new ModelAuthRequest("POST", URI.create(uri), JavaMap.of());
    }
}
