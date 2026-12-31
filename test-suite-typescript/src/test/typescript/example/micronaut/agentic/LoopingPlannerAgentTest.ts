import { Property } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { LoopingPlannerAgent } from "./LoopingPlannerAgent";

@MicronautTest({ startApplication: false, environments: ["agentic-test"] })
@Property({ name: "spec.name", value: "LoopingPlannerAgentTest" })
export class LoopingPlannerAgentTest {

    @Test
    testDeclarativeLoop(agent: LoopingPlannerAgent): void {
        const result = agent.translatesInLoop("music and cooking");
        Assertions.assertFalse(result === "");
    }
}
