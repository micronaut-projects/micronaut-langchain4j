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
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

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
        List<ClassElement> classHierarchy = classHierarchy(element);
        List<ClassElement> methodHierarchy = methodHierarchy(element);
        for (String guardrails : GUARDRAILS) {
            inherit(element, guardrails, classHierarchy.stream());
            for (MethodElement tool : tools) {
                // from the tool class, not from the class declaring the method: an interface of the tool class can
                // declare a method that a superclass implements
                inherit(tool, guardrails, methodHierarchy.stream().flatMap(type -> overridden(type, tool)));
            }
        }
    }

    /**
     * Copies the annotation of the nearest declaration, unless the element has its own.
     */
    private static void inherit(Element element, String annotation, Stream<? extends Element> declarations) {
        if (element.hasDeclaredAnnotation(annotation)) {
            return;
        }
        declarations
            .filter(declaration -> declaration.hasDeclaredAnnotation(annotation))
            .findFirst()
            .map(declaration -> declaration.getDeclaredAnnotation(annotation))
            .ifPresent(element::annotate);
    }

    /**
     * @return The superclasses, then the interfaces, in the order in which LangChain4j looks for a class annotation
     */
    private static List<ClassElement> classHierarchy(ClassElement type) {
        Map<String, ClassElement> hierarchy = new LinkedHashMap<>();
        Deque<ClassElement> interfaces = new ArrayDeque<>(type.getInterfaces());
        for (ClassElement superType = type.getSuperType().orElse(null); superType != null; superType = superType.getSuperType().orElse(null)) {
            hierarchy.put(superType.getName(), superType);
            interfaces.addAll(superType.getInterfaces());
        }
        while (!interfaces.isEmpty()) {
            ClassElement next = interfaces.removeFirst();
            if (hierarchy.putIfAbsent(next.getName(), next) == null) {
                interfaces.addAll(next.getInterfaces());
            }
        }
        return List.copyOf(hierarchy.values());
    }

    /**
     * @return The supertypes, breadth first, in the order in which LangChain4j looks for an overridden method
     */
    private static List<ClassElement> methodHierarchy(ClassElement type) {
        Map<String, ClassElement> hierarchy = new LinkedHashMap<>();
        Deque<ClassElement> types = new ArrayDeque<>(List.of(type));
        while (!types.isEmpty()) {
            ClassElement next = types.removeFirst();
            List<ClassElement> supertypes = new ArrayList<>();
            next.getSuperType().ifPresent(supertypes::add);
            supertypes.addAll(next.getInterfaces());
            for (ClassElement supertype : supertypes) {
                if (hierarchy.putIfAbsent(supertype.getName(), supertype) == null) {
                    types.add(supertype);
                }
            }
        }
        return List.copyOf(hierarchy.values());
    }

    /**
     * The signatures are compared too: the compiler does not consider that a method overrides the one of an interface
     * that its own class does not implement.
     */
    private static Stream<MethodElement> overridden(ClassElement type, MethodElement tool) {
        return type.getEnclosedElements(ElementQuery.ALL_METHODS.onlyDeclared().onlyInstance().named(tool.getName()))
            .stream()
            .filter(candidate -> isOverridable(candidate, tool)
                && (tool.overrides(candidate) || Arrays.equals(parameterTypes(candidate), parameterTypes(tool))));
    }

    /**
     * A private method, or a package-private one of another package, is another method with the same signature.
     */
    private static boolean isOverridable(MethodElement candidate, MethodElement tool) {
        if (candidate.isPrivate()) {
            return false;
        }
        return candidate.isPublic() || candidate.isProtected() || candidate.getDeclaringType().isInterface()
            || candidate.getDeclaringType().getPackageName().equals(tool.getDeclaringType().getPackageName());
    }

    private static String[] parameterTypes(MethodElement method) {
        // the generic types: the parameter of an implementation is the type argument of the interface
        return Arrays.stream(method.getSuspendParameters())
            .map(ParameterElement::getGenericType)
            .map(type -> type.getName() + "[]".repeat(type.getArrayDimensions()))
            .toArray(String[]::new);
    }
}
