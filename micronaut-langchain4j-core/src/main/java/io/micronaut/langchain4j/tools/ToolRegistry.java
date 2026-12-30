/*
 * Copyright 2017-2024 original authors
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
package io.micronaut.langchain4j.tools;

import dev.langchain4j.agent.tool.CompensateFor;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.service.IllegalConfigurationException;
import dev.langchain4j.service.tool.AiServiceTool;
import io.micronaut.context.BeanContext;
import io.micronaut.context.processor.ExecutableMethodProcessor;

import io.micronaut.inject.BeanDefinition;
import io.micronaut.inject.ExecutableMethod;
import jakarta.inject.Singleton;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Register of tools.
 */
@Singleton
public class ToolRegistry implements ExecutableMethodProcessor<Tool> {
    private static final Logger LOG = LoggerFactory.getLogger(ToolRegistry.class);

    private final Map<BeanDefinition<?>, List<ExecutableMethod<?, ?>>> beansWithTools = new LinkedHashMap<>();
    private final BeanContext beanContext;

    public ToolRegistry(BeanContext beanContext) {
        this.beanContext = beanContext;
    }

    @Override
    public <B> void process(BeanDefinition<B> beanDefinition, ExecutableMethod<B, ?> method) {
        List<ExecutableMethod<?, ?>> methods = this.beansWithTools.computeIfAbsent(beanDefinition, definition -> new ArrayList<>());
        if (!methods.contains(method)) {
            methods.add(method);
        }
    }

    /**
     * Get all available tools.
     * @return The tools
     */
    public List<Object> getAllTools() {
        return this.beansWithTools.keySet().stream()
            .map(definition -> (Object) beanContext.getBean(definition))
            .toList();
    }

    /**
     * Get tools for the given types.
     * @param toolTypes The tool types.
     * @return A list of types
     */
    public List<Object> getToolsTyped(Set<?> toolTypes) {
        return this.beansWithTools.keySet().stream()
            .filter(definition -> toolTypes.contains(definition.getBeanType()))
            .map(definition -> (Object) beanContext.getBean(definition))
            .toList();
    }

    /**
     * Get the tools of the beans of the given types, as {@link AiServiceTool}s invoking the {@link Tool} methods through
     * their Micronaut {@link ExecutableMethod}: unlike the tool objects of {@link #getToolsTyped(Set)}, they let
     * LangChain4j call the tools without scanning and invoking the methods reflectively.
     *
     * @param toolTypes The tool types
     * @return The tools
     * @since 2.4.0
     */
    @NonNull
    public List<AiServiceTool> getAiServiceTools(@NonNull Set<?> toolTypes) {
        return aiServiceTools(definition -> toolTypes.contains(definition.getBeanType()));
    }

    /**
     * Get all available tools, as {@link AiServiceTool}s invoking the {@link Tool} methods through their Micronaut
     * {@link ExecutableMethod}.
     *
     * @return The tools
     * @since 2.4.0
     */
    @NonNull
    public List<AiServiceTool> getAllAiServiceTools() {
        return aiServiceTools(definition -> true);
    }

    private List<AiServiceTool> aiServiceTools(Predicate<BeanDefinition<?>> filter) {
        List<BeanDefinition<?>> definitions = this.beansWithTools.keySet().stream().filter(filter).toList();
        Map<String, Compensation> compensations = new HashMap<>();
        for (BeanDefinition<?> definition : definitions) {
            for (ExecutableMethod<?, ?> method : compensatingMethods(definition)) {
                method.stringValue(CompensateFor.class)
                    .ifPresent(tool -> {
                        Compensation compensation = new Compensation(definition, method);
                        Compensation other = compensations.put(tool, compensation);
                        if (other != null) {
                            throw IllegalConfigurationException.illegalConfiguration(
                                "The tool '%s' has several compensating actions: %s and %s", tool, other, compensation);
                        }
                    });
            }
        }
        // one instance of each bean, also for the scopes that create several: an action can need the state of its tool
        Map<BeanDefinition<?>, Object> beans = new HashMap<>();
        List<AiServiceTool> tools = new ArrayList<>();
        for (BeanDefinition<?> definition : definitions) {
            Object bean = beans.computeIfAbsent(definition, beanContext::getBean);
            for (ExecutableMethod<?, ?> method : beansWithTools.getOrDefault(definition, List.of())) {
                AiServiceTool.Builder tool = ExecutableMethodToolExecutor.toolBuilder(bean, method)
                    .toolInputGuardrails(ToolGuardrails.input(beanContext, definition, method))
                    .toolOutputGuardrails(ToolGuardrails.output(beanContext, definition, method));
                Compensation compensation = compensations.remove(ExecutableMethodToolExecutor.toolName(method));
                if (compensation != null) {
                    addCompensatingAction(tool, beans.computeIfAbsent(compensation.definition(), beanContext::getBean), compensation, method);
                }
                tools.add(tool.build());
            }
        }
        compensations.forEach((tool, compensation) ->
            LOG.warn("The compensating action @CompensateFor(\"{}\") on {} never runs: the tool does not exist", tool, compensation));
        return tools;
    }

    private void addCompensatingAction(AiServiceTool.Builder tool, Object bean, Compensation compensation, ExecutableMethod<?, ?> toolMethod) {
        ExecutableMethod<?, ?> method = compensation.method();
        if (ExecutableMethodToolExecutor.acceptsToolExecution(method)
            || Arrays.equals(method.getArgumentTypes(), toolMethod.getArgumentTypes())) {
            tool.compensatingAction(ExecutableMethodToolExecutor.compensatingAction(bean, toolMethod, method));
        } else {
            LOG.warn("The compensating action @CompensateFor(\"{}\") on {} never runs: it must have the same parameter types as the tool"
                + " or a single ToolExecution parameter", ExecutableMethodToolExecutor.toolName(toolMethod), compensation);
        }
    }

    /**
     * @param definition The definition of a tool bean
     * @return The {@link CompensateFor} methods of the bean
     */
    static List<ExecutableMethod<?, ?>> compensatingMethods(BeanDefinition<?> definition) {
        List<ExecutableMethod<?, ?>> methods = new ArrayList<>();
        for (ExecutableMethod<?, ?> method : definition.getExecutableMethods()) {
            if (method.hasAnnotation(CompensateFor.class)) {
                methods.add(method);
            }
        }
        return methods;
    }

    /**
     * A {@link CompensateFor} method.
     *
     * @param definition The definition of the bean declaring the method
     * @param method     The method
     */
    private record Compensation(BeanDefinition<?> definition, ExecutableMethod<?, ?> method) {
        @Override
        public String toString() {
            return definition.getBeanType().getName() + "." + method.getMethodName();
        }
    }
}
