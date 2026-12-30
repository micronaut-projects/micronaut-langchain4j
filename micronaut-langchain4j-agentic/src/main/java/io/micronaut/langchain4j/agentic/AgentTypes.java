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
package io.micronaut.langchain4j.agentic;

import io.micronaut.context.BeanContext;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.annotation.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The bean context that created each agent type, for the LangChain4j services that are loaded once for the process and
 * only receive the type of the agent.
 */
@Internal
final class AgentTypes {

    private static final Map<Class<?>, BeanContext> CONTEXTS = new ConcurrentHashMap<>();

    private AgentTypes() {
    }

    static void register(Class<?> agentType, BeanContext beanContext) {
        CONTEXTS.put(agentType, beanContext);
    }

    static @Nullable BeanContext contextOf(@Nullable Class<?> agentType) {
        return agentType == null ? null : CONTEXTS.get(agentType);
    }

    static void release(BeanContext beanContext) {
        CONTEXTS.values().removeIf(context -> context == beanContext);
    }
}
