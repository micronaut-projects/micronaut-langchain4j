/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.langchain4j.dev;

import io.micronaut.context.reload.ResourceKind;
import io.micronaut.context.watch.ResourceChange;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Which change of the resources reads an in-memory embedding store again: the file it was read from, not a copy of the
 * same path in another root, which the resource lookup shadows.
 */
class StoreFileChangeTest {

    private static final String PATH = "classpath:stores/docs.json";
    private static final Path FIRST = Path.of("/project/first").toAbsolutePath();
    private static final Path SECOND = Path.of("/project/second").toAbsolutePath();
    private static final Path LOADED = FIRST.resolve("stores/docs.json");
    private static final Path SHADOWED = SECOND.resolve("stores/docs.json");
    private static final URI LOADED_URI = LOADED.toUri();
    private static final URI SHADOWED_URI = SHADOWED.toUri();
    private static final URI IN_JAR = URI.create("jar:" + FIRST.resolve("lib.jar").toUri() + "!/stores/docs.json");

    @Test
    void theFileTheStoreWasReadFromReadsItAgain() {
        assertTrue(DevelopmentAiServicesReloader.affects(changed(LOADED), PATH, LOADED_URI, LOADED_URI));
        assertTrue(DevelopmentAiServicesReloader.affects(removed(LOADED), PATH, LOADED_URI, SHADOWED_URI), "the shadowed copy is read now");
    }

    @Test
    void aShadowedCopyOfTheSamePathLeavesTheStore() {
        assertFalse(DevelopmentAiServicesReloader.affects(changed(SHADOWED), PATH, LOADED_URI, LOADED_URI));
        assertFalse(DevelopmentAiServicesReloader.affects(removed(SHADOWED), PATH, LOADED_URI, LOADED_URI));
    }

    @Test
    void aNewCopyThatShadowsTheFileReadsTheStoreAgain() {
        assertTrue(DevelopmentAiServicesReloader.affects(changed(SHADOWED), PATH, LOADED_URI, SHADOWED_URI));
    }

    @Test
    void aFileOfTheSamePathLeavesAStoreReadFromAJarThatStillWins() {
        assertFalse(DevelopmentAiServicesReloader.affects(changed(SHADOWED), PATH, IN_JAR, IN_JAR));
        assertFalse(DevelopmentAiServicesReloader.affects(removed(SHADOWED), PATH, IN_JAR, IN_JAR));
        assertTrue(DevelopmentAiServicesReloader.affects(changed(SHADOWED), PATH, IN_JAR, SHADOWED_URI), "a new copy that shadows the JAR");
        Path archive = FIRST.resolve("lib.jar");
        assertTrue(DevelopmentAiServicesReloader.affects(changed(archive), PATH, IN_JAR, IN_JAR), "the JAR replaced");
        assertTrue(DevelopmentAiServicesReloader.affects(removed(archive), PATH, IN_JAR, null), "the JAR removed");
    }

    @Test
    void withoutTheFileItWasReadFromAnyCopyRemovedReadsItAgain() {
        assertFalse(DevelopmentAiServicesReloader.affects(changed(SHADOWED), PATH, null, LOADED_URI));
        assertTrue(DevelopmentAiServicesReloader.affects(removed(SHADOWED), PATH, null, LOADED_URI));
        // nothing resolved: any copy of the path under a root
        assertTrue(DevelopmentAiServicesReloader.affects(changed(SHADOWED), PATH, null, null));
        assertFalse(DevelopmentAiServicesReloader.affects(changed(SECOND.resolve("archive/stores/docs.json")), PATH, null, null));
    }

    @Test
    void aFilePathIsTheChangedFileItself() {
        Path file = SECOND.resolve("stores/docs.json");
        String path = "file:" + file;
        assertTrue(DevelopmentAiServicesReloader.affects(changed(file), path, null, null));
        assertTrue(DevelopmentAiServicesReloader.affects(removed(file), path, null, null));
        assertFalse(DevelopmentAiServicesReloader.affects(changed(LOADED), path, null, null));
        assertFalse(DevelopmentAiServicesReloader.affects(changed(file), "file:", null, null), "no file");
    }

    @Test
    void aClasspathPathIsRelativeToTheRootsWhateverItsPrefix() {
        assertTrue(DevelopmentAiServicesReloader.affects(changed(LOADED), "//stores/docs.json", null, null));
        assertTrue(DevelopmentAiServicesReloader.affects(changed(LOADED), "classpath:/stores/docs.json", null, null));
        assertFalse(DevelopmentAiServicesReloader.affects(changed(LOADED), "classpath:/", null, null), "no resource");
        assertFalse(DevelopmentAiServicesReloader.affects(changed(LOADED), "stores/other.json", null, null));
    }

    private static ResourceChange changed(Path file) {
        return new ResourceChange(ResourceKind.CONFIG, List.of(FIRST, SECOND), List.of(file), List.of(), false);
    }

    private static ResourceChange removed(Path file) {
        return new ResourceChange(ResourceKind.CONFIG, List.of(FIRST, SECOND), List.of(), List.of(file), false);
    }
}
