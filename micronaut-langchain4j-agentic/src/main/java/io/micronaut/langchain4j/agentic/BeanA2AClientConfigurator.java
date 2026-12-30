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

import dev.langchain4j.agentic.a2a.A2AClientConfigurator;
import dev.langchain4j.agentic.a2a.A2AClientContext;
import io.micronaut.context.BeanContext;
import io.micronaut.core.annotation.Internal;
import org.a2aproject.sdk.client.ClientBuilder;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Applies the {@link A2AClientConfigurator} beans to the A2A client agents that the {@link AgenticServiceFactory}
 * creates. LangChain4j loads the configurators once, as Java services, so the beans are those of the bean context that
 * created the agent.
 *
 * @since 2.5.0
 */
@Internal
public final class BeanA2AClientConfigurator implements A2AClientConfigurator {

    @Override
    public Map<String, String> agentCardHeaders(A2AClientContext context) {
        return headers(context, configurator -> configurator.agentCardHeaders(context));
    }

    @Override
    public Map<String, String> messageHeaders(A2AClientContext context) {
        return headers(context, configurator -> configurator.messageHeaders(context));
    }

    @Override
    public void customize(A2AClientContext context, ClientBuilder clientBuilder) {
        configurators(context).forEach(configurator -> configurator.customize(context, clientBuilder));
    }

    private static Map<String, String> headers(A2AClientContext context, Function<A2AClientConfigurator, Map<String, String>> headers) {
        Map<String, String> merged = new HashMap<>();
        for (A2AClientConfigurator configurator : configurators(context)) {
            Map<String, String> configured = headers.apply(configurator);
            if (configured != null) {
                merged.putAll(configured);
            }
        }
        return merged;
    }

    private static Collection<A2AClientConfigurator> configurators(A2AClientContext context) {
        BeanContext beanContext = AgentTypes.contextOf(context.agentInterface());
        return beanContext == null ? List.of() : beanContext.getBeansOfType(A2AClientConfigurator.class);
    }
}
