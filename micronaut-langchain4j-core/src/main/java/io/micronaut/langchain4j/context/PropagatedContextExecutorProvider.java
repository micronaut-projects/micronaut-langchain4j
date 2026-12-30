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
package io.micronaut.langchain4j.context;

import dev.langchain4j.spi.CapturedContext;
import dev.langchain4j.spi.ExecutorProvider;
import dev.langchain4j.spi.PrioritizedFactory;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.propagation.PropagatedContext;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.Executor;

/**
 * Propagates the Micronaut {@link PropagatedContext} of the caller of an AI service (the HTTP request, the tracing
 * span, the MDC...) to the work that LangChain4j runs on other threads: the tools, the retrieval and the moderation.
 *
 * <p>It keeps LangChain4j's executor, and yields to the other implementations, so that an {@link ExecutorProvider} service of the
 * application replaces it.</p>
 *
 * @since 2.5.0
 */
@Internal
public final class PropagatedContextExecutorProvider implements ExecutorProvider, PrioritizedFactory {

    @Override
    public @Nullable Executor executor() {
        return null;
    }

    @Override
    public CapturedContext captureContext() {
        return PropagatedContext.find()
            .<CapturedContext>map(context -> context::wrap)
            .orElse(CapturedContext.NONE);
    }

    @Override
    public int priority() {
        return YIELDS_TO_OTHERS;
    }
}
