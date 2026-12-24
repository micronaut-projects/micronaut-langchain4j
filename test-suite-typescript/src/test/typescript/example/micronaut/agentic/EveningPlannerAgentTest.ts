import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { EveningPlannerAgent } from "./EveningPlannerAgent";

@MicronautTest({ startApplication: false, environments: ["agentic-test"] })
export class EveningPlannerAgentTest {

    @Test
    testDeclarativeSequence(agent: EveningPlannerAgent): void {
        const plan = agent.plan("music and cooking");
        Assertions.assertFalse(plan === "");
    }
}
