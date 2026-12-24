import { Agent } from "java:dev.langchain4j.agentic";
import { Output, ParallelAgent, ParallelExecutor } from "java:dev.langchain4j.agentic.declarative";
import { UserMessage, V } from "java:dev.langchain4j.service";
import { AgenticService } from "java:io.micronaut.langchain4j.agentic.annotation";
import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Executor, ForkJoinPool } from "java:java.util.concurrent";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { provided } from "micronaut";

@AgenticService
export abstract class MusicPlanner {

    @UserMessage(`
        Choose a band which plays music in the {{style}} style.
        Answer with the name of the band only: no details, no explanation.
        `)
    @Agent({ outputKey: "band" })
    suggestBand(@V("style") style: string): string {
        return provided();
    }
}

@AgenticService
export abstract class DinnerPlanner {

    @UserMessage(`
        Choose a menu for dinner for the following mood: {{mood}}
        Answer with the menu only: no details, no explanations.
        `)
    @Agent({ outputKey: "menu" })
    suggestMenu(@V("mood") mood: string): string {
        return provided();
    }
}

/**
 * Demonstrates declarative ParallelAgent orchestration using Micronaut DI.
 */
@AgenticService({ outputKey: "plan" })
export abstract class EveningPlanner {

    @ParallelAgent({
        subAgents: [
            MusicPlanner,
            DinnerPlanner
        ],
        outputKey: "plan",
        name: "planEvening"
    })
    plan(@V("style") style: string, @V("mood") mood: string): string {
        return provided();
    }

    // Use a shared executor for parallel execution
    @ParallelExecutor
    static executor(): Executor {
        return ForkJoinPool.commonPool();
    }

    // Aggregate the parallel outputs into a single "plan" string
    @Output
    static aggregate(@V("band") band: string | null, @V("menu") menu: string | null): string {
        const parts: string[] = [];
        if (band?.trim()) {
            parts.push(`Play: ${band.trim()}`);
        }
        if (menu?.trim()) {
            parts.push(`Menu: ${menu.trim()}`);
        }
        return parts.join(" | ");
    }
}

/**
 * Validates declarative ParallelAgent workflow wiring through @AgenticService.
 * Ensures Micronaut DI correctly builds the agentic system and executes the parallel plan.
 */
@ExecuteOn(TaskExecutors.BLOCKING)
@MicronautTest({ startApplication: false, environments: ["agentic-test"] })
export class ParallelPlanningAgentTest {

    @Test
    testDeclarativeParallel(agent: EveningPlanner): void {
        const plan = agent.plan("jazz", "romantic");
        Assertions.assertEquals("Play: agentic test response | Menu: agentic test response", plan);
    }
}
