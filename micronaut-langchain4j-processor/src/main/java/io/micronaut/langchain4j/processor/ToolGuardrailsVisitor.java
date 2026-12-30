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
package io.micronaut.langchain4j.processor;

import dev.langchain4j.agent.tool.Tool;
import io.micronaut.core.annotation.AnnotationValue;
import io.micronaut.core.annotation.Internal;
import io.micronaut.inject.ast.ClassElement;
import io.micronaut.inject.ast.Element;
import io.micronaut.inject.ast.ElementQuery;
import io.micronaut.inject.ast.MethodElement;
import io.micronaut.inject.ast.ParameterElement;
import io.micronaut.inject.visitor.TypeElementVisitor;
import io.micronaut.inject.visitor.VisitorContext;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Copies the tool guardrails that a tool class inherits from its supertypes, and a {@link Tool} method from the methods
 * it overrides, to the class and to the method. The annotations are not inherited: LangChain4j looks for them
 * reflectively, while the tools of Micronaut are read from the annotation metadata, also in a native image.
 *
 * @since 2.5.0
 */
@Internal
public class ToolGuardrailsVisitor implements TypeElementVisitor<Object, Object> {

    private static final List<String> GUARDRAILS = List.of(
        "dev.langchain4j.service.guardrail.ToolInputGuardrails",
        "dev.langchain4j.service.guardrail.ToolOutputGuardrails"
    );

    @Override
    public Set<String> getSupportedAnnotationNames() {
        return Set.of(Tool.class.getName());
    }

    @Override
    public VisitorKind getVisitorKind() {
        return VisitorKind.ISOLATING;
    }

    @Override
    public void visitClass(ClassElement element, VisitorContext context) {
        List<MethodElement> tools = element.getEnclosedElements(
            ElementQuery.ALL_METHODS.onlyInstance().annotated(metadata -> metadata.hasAnnotation(Tool.class)));
        if (tools.isEmpty()) {
            return;
        }
        for (String guardrails : GUARDRAILS) {
            inherit(element, guardrails, element, Optional::of);
            for (MethodElement tool : tools) {
                inherit(tool, guardrails, tool.getDeclaringType(), type -> overridden(type, tool));
            }
        }
    }

    /**
     * Copies the annotation of the nearest declaration, unless the element has its own.
     */
    private static void inherit(Element element, String annotation, ClassElement type, Function<ClassElement, Optional<? extends Element>> declaration) {
        if (element.hasDeclaredAnnotation(annotation)) {
            return;
        }
        Set<String> visited = new HashSet<>();
        Deque<ClassElement> supertypes = new ArrayDeque<>(supertypes(type));
        while (!supertypes.isEmpty()) {
            ClassElement supertype = supertypes.removeFirst();
            if (!visited.add(supertype.getName())) {
                continue;
            }
            Element declared = declaration.apply(supertype).orElse(null);
            if (declared != null && declared.hasDeclaredAnnotation(annotation)) {
                AnnotationValue<?> value = declared.getDeclaredAnnotation(annotation);
                if (value != null) {
                    element.annotate(value);
                }
                return;
            }
            supertypes.addAll(supertypes(supertype));
        }
    }

    private static Collection<ClassElement> supertypes(ClassElement type) {
        List<ClassElement> supertypes = new ArrayList<>();
        type.getSuperType().ifPresent(supertypes::add);
        supertypes.addAll(type.getInterfaces());
        return supertypes;
    }

    private static Optional<MethodElement> overridden(ClassElement type, MethodElement method) {
        return type.getEnclosedElements(ElementQuery.ALL_METHODS.onlyDeclared().onlyInstance().named(method.getName()))
            .stream()
            .filter(candidate -> Arrays.equals(parameterTypes(candidate), parameterTypes(method)))
            .findFirst();
    }

    private static String[] parameterTypes(MethodElement method) {
        // the generic types: the parameter of an implementation is the type argument of the interface
        return Arrays.stream(method.getSuspendParameters())
            .map(ParameterElement::getGenericType)
            .map(type -> type.getName() + "[]".repeat(type.getArrayDimensions()))
            .toArray(String[]::new);
    }
}
