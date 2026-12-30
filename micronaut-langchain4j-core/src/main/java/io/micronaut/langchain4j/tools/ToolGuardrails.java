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
package io.micronaut.langchain4j.tools;

import dev.langchain4j.guardrail.ToolInputGuardrail;
import dev.langchain4j.guardrail.ToolOutputGuardrail;
import dev.langchain4j.service.guardrail.ToolInputGuardrails;
import dev.langchain4j.service.guardrail.ToolOutputGuardrails;
import io.micronaut.context.BeanContext;
import io.micronaut.core.annotation.AnnotationMetadata;
import io.micronaut.core.annotation.Internal;
import io.micronaut.inject.BeanDefinition;
import io.micronaut.inject.ExecutableMethod;
import io.micronaut.langchain4j.utils.GuardrailUtils;

import java.lang.annotation.Annotation;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * Resolves the guardrails of the {@link dev.langchain4j.agent.tool.Tool} methods, which LangChain4j only reads for the
 * tools it executes itself. The guardrails of the class surround those of the method: its input guardrails run first and
 * its output guardrails last.
 *
 * <p>{@code micronaut-langchain4j-processor} copies the annotations inherited from the supertypes and the overridden
 * methods at compilation time, so no reflection is needed.</p>
 */
@Internal
final class ToolGuardrails {

    private ToolGuardrails() {
    }

    static List<ToolInputGuardrail> input(BeanContext beanContext, BeanDefinition<?> definition, ExecutableMethod<?, ?> method) {
        return resolve(beanContext, Stream.concat(
            classGuardrails(definition, ToolInputGuardrails.class),
            methodGuardrails(method, ToolInputGuardrails.class)));
    }

    static List<ToolOutputGuardrail> output(BeanContext beanContext, BeanDefinition<?> definition, ExecutableMethod<?, ?> method) {
        return resolve(beanContext, Stream.concat(
            methodGuardrails(method, ToolOutputGuardrails.class),
            classGuardrails(definition, ToolOutputGuardrails.class)));
    }

    /**
     * A guardrail class declared by both the class and the method runs once, at its first position.
     */
    @SuppressWarnings("unchecked")
    private static <G> List<G> resolve(BeanContext beanContext, Stream<Class<?>> guardrailClasses) {
        return guardrailClasses.distinct()
            .map(guardrailClass -> GuardrailUtils.<G>resolve(beanContext, (Class<? extends G>) guardrailClass))
            .toList();
    }

    private static Stream<Class<?>> classGuardrails(BeanDefinition<?> definition, Class<? extends Annotation> annotationType) {
        return Arrays.stream(definition.getAnnotationMetadata().classValues(annotationType));
    }

    private static Stream<Class<?>> methodGuardrails(ExecutableMethod<?, ?> method, Class<? extends Annotation> annotationType) {
        // declared: the metadata of the method also has the annotations of its class
        AnnotationMetadata metadata = method.getAnnotationMetadata().getDeclaredMetadata();
        return Arrays.stream(metadata.classValues(annotationType));
    }
}
