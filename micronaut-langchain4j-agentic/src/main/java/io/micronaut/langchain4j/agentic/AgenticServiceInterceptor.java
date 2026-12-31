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

import io.micronaut.aop.InterceptorBean;
import io.micronaut.aop.MethodInterceptor;
import io.micronaut.aop.MethodInvocationContext;
import io.micronaut.context.BeanContext;
import io.micronaut.core.annotation.AnnotationValue;
import io.micronaut.core.annotation.Experimental;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.langchain4j.agentic.annotation.AgenticService;

import java.util.Objects;
import java.util.Set;

/**
 * Interceptor that builds and caches a LangChain4j declarative agentic service instance
 * from an interface annotated with {@link AgenticService}.
 *
 * Agents are created via {@link AgenticServiceFactory#buildAgenticService(BeanContext, AgenticServiceInfo)}
 * which delegates to LangChain4j's declarative API (AgenticServices.createAgenticSystem).
 */
@InterceptorBean(AgenticService.class)
@Experimental
public final class AgenticServiceInterceptor implements MethodInterceptor<Object, Object> {

    public static final String TOOLS_MEMBER = "tools";
    public static final String NAMED_MEMBER = "named";
    public static final String OUTPUT_KEY_MEMBER = "outputKey";

    private final BeanContext beanContext;
    private final AgentRegistry agentRegistry;
    private final AgenticServiceFactory agenticServiceFactory;

    public AgenticServiceInterceptor(BeanContext beanContext,
                                     AgentRegistry agentRegistry,
                                     AgenticServiceFactory agenticServiceFactory) {
        this.beanContext = beanContext;
        this.agentRegistry = agentRegistry;
        this.agenticServiceFactory = agenticServiceFactory;
    }

    @Override
    public @Nullable Object intercept(MethodInvocationContext<Object, Object> context) {
        var target = cachedAgent(context);
        return context.getExecutableMethod().invoke(target, context.getParameterValues());
    }

    private Object cachedAgent(MethodInvocationContext<Object, Object> context) {
        var agentType = agentType(context);
        var iface = resolveAgentInterface(agentType);
        var annotation = Objects.requireNonNull(context.getAnnotation(AgenticService.class), "@AgenticService");
        return agentRegistry.getOrCreateAgent(iface, () -> resolveAgent(annotation, agentType));
    }

    /**
     * The declaring type of an inherited method, such as those of {@code AgenticScopeAccess}, is not the agent: the
     * introduced bean implements the interface that is.
     */
    @SuppressWarnings("unchecked")
    private static Class<Object> agentType(MethodInvocationContext<Object, Object> context) {
        var iface = resolveAgentInterface(context.getTarget().getClass());
        return iface.isInterface() ? (Class<Object>) iface : context.getDeclaringType();
    }

    private Object resolveAgent(AnnotationValue<AgenticService> annotation,
                                Class<Object> agentType) {
        var name = annotation != null ? annotation.stringValue(NAMED_MEMBER).orElse(null) : null;
        var tools = (annotation != null && annotation.contains(TOOLS_MEMBER))
            ? Set.of(annotation.classValues(TOOLS_MEMBER)) : null;
        var outputKey = annotation != null && annotation.contains(OUTPUT_KEY_MEMBER)
            ? annotation.stringValue(OUTPUT_KEY_MEMBER).orElse(null) : null;
        if (outputKey != null && outputKey.trim().isEmpty()) {
            outputKey = null;
        }

        var def = new AgenticServiceInfo<>(
            beanContext.getBeanDefinition(agentType),
            agentType,
            name,
            tools,
            outputKey
        );

        return agenticServiceFactory.buildAgenticService(beanContext, def);
    }

    /**
     * For Micronaut introduction proxies (e.g. GreeterAgent$Intercepted), return the original
     * agent interface annotated with {@link AgenticService}, otherwise return the given type.
     *
     * @param beanType The bean type that may be an intercepted class
     * @return The agent interface annotated with {@link AgenticService} or the provided type if already an interface
     */
    public static Class<?> resolveAgentInterface(Class<?> beanType) {
        if (beanType.isInterface()) {
            return beanType;
        }
        for (var iface : beanType.getInterfaces()) {
            if (iface.isAnnotationPresent(AgenticService.class)) {
                return iface;
            }
        }
        return beanType;
    }

}
