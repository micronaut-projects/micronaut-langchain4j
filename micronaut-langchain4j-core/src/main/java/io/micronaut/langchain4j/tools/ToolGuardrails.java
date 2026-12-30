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
import dev.langchain4j.internal.Utils;
import dev.langchain4j.service.guardrail.ToolInputGuardrails;
import dev.langchain4j.service.guardrail.ToolOutputGuardrails;
import io.micronaut.context.BeanContext;
import io.micronaut.core.annotation.AnnotationMetadata;
import io.micronaut.inject.BeanDefinition;
import io.micronaut.inject.ExecutableMethod;
import io.micronaut.langchain4j.utils.GuardrailUtils;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * The guardrails of the {@link ToolInputGuardrails} and {@link ToolOutputGuardrails} annotations of a tool, resolved
 * as beans. LangChain4j only reads these annotations for the tools it invokes reflectively, so they are given to it as
 * the guardrails of the tool, in the order it documents: the class ones before the method ones for the input, and after
 * them for the output. Within the class and within the method, the nearest declaration wins.
 */
final class ToolGuardrails {

    private ToolGuardrails() {
    }

    static List<ToolInputGuardrail> input(BeanContext beanContext, BeanDefinition<?> definition, ExecutableMethod<?, ?> method) {
        return resolve(beanContext, Stream.concat(
            classGuardrails(definition, ToolInputGuardrails.class, ToolInputGuardrails::value),
            methodGuardrails(method, ToolInputGuardrails.class, ToolInputGuardrails::value)));
    }

    static List<ToolOutputGuardrail> output(BeanContext beanContext, BeanDefinition<?> definition, ExecutableMethod<?, ?> method) {
        return resolve(beanContext, Stream.concat(
            methodGuardrails(method, ToolOutputGuardrails.class, ToolOutputGuardrails::value),
            classGuardrails(definition, ToolOutputGuardrails.class, ToolOutputGuardrails::value)));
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

    private static <A extends Annotation> Stream<Class<?>> classGuardrails(
        BeanDefinition<?> definition, Class<A> annotationType, Function<A, Class<?>[]> value) {
        AnnotationMetadata metadata = definition.getAnnotationMetadata();
        if (metadata.hasAnnotation(annotationType)) {
            return Arrays.stream(metadata.classValues(annotationType));
        }
        // the annotations are not inherited: LangChain4j looks for them on the superclasses, then on the interfaces
        Deque<Class<?>> interfaces = new ArrayDeque<>();
        for (Class<?> type = definition.getBeanType(); type != null && type != Object.class; type = type.getSuperclass()) {
            A annotation = type.getDeclaredAnnotation(annotationType);
            if (annotation != null) {
                return Arrays.stream(value.apply(annotation));
            }
            interfaces.addAll(List.of(type.getInterfaces()));
        }
        while (!interfaces.isEmpty()) {
            Class<?> type = interfaces.removeFirst();
            A annotation = type.getDeclaredAnnotation(annotationType);
            if (annotation != null) {
                return Arrays.stream(value.apply(annotation));
            }
            interfaces.addAll(List.of(type.getInterfaces()));
        }
        return Stream.empty();
    }

    private static <A extends Annotation> Stream<Class<?>> methodGuardrails(
        ExecutableMethod<?, ?> method, Class<A> annotationType, Function<A, Class<?>[]> value) {
        // declared: the metadata of the method also has the annotations of its class
        AnnotationMetadata metadata = method.getAnnotationMetadata().getDeclaredMetadata();
        if (metadata.hasAnnotation(annotationType)) {
            return Arrays.stream(metadata.classValues(annotationType));
        }
        // the methods it overrides
        Method targetMethod;
        try {
            targetMethod = method.getTargetMethod();
        } catch (NoSuchMethodError e) {
            // a native image without the reflection metadata of the method, or a method without a Java declaration
            return Stream.empty();
        }
        return Utils.getAnnotatedMethod(targetMethod, annotationType)
            .map(annotated -> annotated.getAnnotation(annotationType))
            .stream()
            .flatMap(annotation -> Arrays.stream(value.apply(annotation)));
    }
}
