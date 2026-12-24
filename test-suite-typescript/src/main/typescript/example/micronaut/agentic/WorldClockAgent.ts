import { McpClientAgent, McpClientSupplier, SequenceAgent } from "java:dev.langchain4j.agentic.declarative";
import { McpClient } from "java:dev.langchain4j.mcp.client";
import { V } from "java:dev.langchain4j.service";
import { Requires } from "java:io.micronaut.context.annotation";
import { AllowsReflection } from "java:io.micronaut.core.annotation";
import { AgenticService } from "java:io.micronaut.langchain4j.agentic.annotation";
import { Named } from "java:jakarta.inject";
import { provided } from "micronaut";

@AllowsReflection
export abstract class CurrentTimeAgent {

    @McpClientAgent({ toolName: "current-time", outputKey: "time" }) // <1>
    currentTime(@V("zone") zone: string): string {
        return provided();
    }

    @McpClientSupplier
    static mcpClient(@Named("time-server") mcpClient: McpClient): McpClient { // <2>
        return mcpClient;
    }
}

/**
 * A workflow whose sub-agent calls a tool of an MCP server through a Micronaut MCP client bean.
 */
@Requires({ beans: [McpClient] })
@AgenticService
export abstract class WorldClockAgent {

    @SequenceAgent({ outputKey: "time", subAgents: [CurrentTimeAgent] })
    time(@V("zone") zone: string): string {
        return provided();
    }
}
