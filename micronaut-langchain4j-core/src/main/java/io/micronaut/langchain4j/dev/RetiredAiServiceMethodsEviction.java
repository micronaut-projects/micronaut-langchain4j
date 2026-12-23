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
import io.micronaut.context.ApplicationContextConfigurer;
import io.micronaut.core.annotation.Internal;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Removes the AI service methods of the retired generations from those LangChain4j validated as the context of the
 * next generation is configured, before it creates any bean: the generation that a development restart stopped has
 * served the requests it drained and stopped its executors, and the next one has started nothing, so no AI service
 * call adds to the set meanwhile, which LangChain4j does without a lock. Removing them as the stopping generation
 * receives the change would race with the calls it still serves. Only the context built on the class loader of the
 * next generation evicts, not another context of the process that starts meanwhile.
 *
 * <p>Registered as a service, so it is loaded with every context; outside development mode, where no restart marks
 * an eviction pending, it only reads a flag as the context starts.</p>
 *
 * @author graemerocher
 * @since 2.5.0
 */
@Internal
public final class RetiredAiServiceMethodsEviction implements ApplicationContextConfigurer {

    /**
     * The class loader of the generation that replaces the one a restart stops, held weakly: only the context built on
     * it evicts, not another context of the process that starts meanwhile.
     */
    private static final AtomicReference<@Nullable WeakReference<ClassLoader>> PENDING = new AtomicReference<>();

    /**
     * Marks the eviction pending: the application restarts, and the generation that stops is retired.
     *
     * @param nextLoader The class loader of the next generation, whose context evicts
     */
    static void restarting(ClassLoader nextLoader) {
        PENDING.set(new WeakReference<>(nextLoader));
    }

    /**
     * @param loader A class loader
     * @return Whether an eviction is pending for the context built on the loader
     */
    static boolean pendingFor(ClassLoader loader) {
        WeakReference<ClassLoader> pending = PENDING.get();
        return pending != null && pending.get() == loader;
    }

    @Override
    public void configure(ApplicationContext applicationContext) {
        WeakReference<ClassLoader> pending = PENDING.get();
        if (pending != null && pending.get() == applicationContext.getClassLoader() && PENDING.compareAndSet(pending, null)) {
            DevelopmentAiServicesReloader.ValidatedMethods.evictRetired();
        }
    }
}
