import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { GreeterAgent } from "./GreeterAgent";

@MicronautTest({ startApplication: false, environments: ["agentic-test"] })
export class AgenticServiceTest {

    @Test
    testAgenticGreeter(agent: GreeterAgent): void {
        const result = agent.greet("John");
        Assertions.assertNotNull(result);
    }
}
