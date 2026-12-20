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

import io.micronaut.context.ApplicationContext;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The AI service methods of a retired generation are removed from those LangChain4j validated as the next context is
 * configured, once a restart marked it, and never otherwise.
 */
class RetiredAiServiceMethodsEvictionTest {

    @Test
    void theMethodsOfARetiredLoaderAreRemovedAsTheNextContextIsConfiguredAfterARestart() throws Exception {
        Set<Method> validated = DevelopmentAiServicesReloader.ValidatedMethods.methods();
        assertNotNull(validated);
        URL classes = Retired.class.getProtectionDomain().getCodeSource().getLocation();
        try (URLClassLoader retired = new URLClassLoader(new URL[] {classes}, ClassLoader.getPlatformClassLoader());
             URLClassLoader next = new URLClassLoader(new URL[0], RetiredAiServiceMethodsEvictionTest.class.getClassLoader())) {
            Method method = retired.loadClass(Retired.class.getName()).getMethod("chat", String.class);
            Method runtime = Retired.class.getMethod("chat", String.class);
            validated.add(method);
            validated.add(runtime);
            try {
                // no restart: a context started now evicts nothing
                ApplicationContext.run().close();
                assertTrue(validated.contains(method));

                RetiredAiServiceMethodsEviction.restarting(next);
                // another context of the process, which is not the next generation, evicts nothing either
                ApplicationContext.run().close();
                assertTrue(validated.contains(method));
                assertTrue(RetiredAiServiceMethodsEviction.pendingFor(next));

                // the configurer is registered as a service, and runs as the context of the next generation is configured
                ApplicationContext.builder().classLoader(next).start().close();

                assertFalse(RetiredAiServiceMethodsEviction.pendingFor(next));
                assertFalse(validated.contains(method), "the method of the retired loader is removed");
                assertTrue(validated.contains(runtime), "the method of the runtime classpath stays");
            } finally {
                validated.remove(method);
                validated.remove(runtime);
            }
        }
    }

    /**
     * An AI service interface, loaded again by a loader that is not of the runtime classpath.
     */
    public interface Retired {
        String chat(String message);
    }
}
