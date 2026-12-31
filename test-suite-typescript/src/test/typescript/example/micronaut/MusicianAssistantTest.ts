import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { Testcontainers } from "java:org.testcontainers.junit.jupiter";
import { MusicianAssistant } from "./MusicianAssistant";

@Testcontainers({ disabledWithoutDocker: true })
@ExecuteOn(TaskExecutors.BLOCKING)
@MicronautTest({ startApplication: false, environments: ["ollama"] })
export class MusicianAssistantTest {

    @Test
    shouldGenerateMusicianTopThreeAlbums(assistant: MusicianAssistant): void {
        const musician = assistant.generateTopThreeAlbums("Miles Davis");

        Assertions.assertTrue(musician.albums.toLowerCase().includes("kind of blue"), musician.albums);
    }
}
