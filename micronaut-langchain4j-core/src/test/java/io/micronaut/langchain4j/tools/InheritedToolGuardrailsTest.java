package io.micronaut.langchain4j.tools;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.guardrail.ToolInputGuardrail;
import dev.langchain4j.guardrail.ToolInputGuardrailRequest;
import dev.langchain4j.guardrail.ToolInputGuardrailResult;
import dev.langchain4j.service.guardrail.ToolInputGuardrails;
import io.micronaut.context.annotation.Property;
import io.micronaut.context.annotation.Requires;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The declarations from which a tool inherits its guardrails.
 */
@MicronautTest(startApplication = false)
@Property(name = "spec.name", value = InheritedToolGuardrailsTest.SPEC_NAME)
class InheritedToolGuardrailsTest {

    static final String SPEC_NAME = "InheritedToolGuardrailsTest";

    @Inject
    ToolRegistry registry;

    private List<Class<?>> guardrails(Class<?> toolType) {
        return registry.getAiServiceTools(Set.of(toolType)).getFirst().toolInputGuardrails().stream()
            .<Class<?>>map(Object::getClass)
            .toList();
    }

    @Test
    void aPrivateMethodOfASuperclassIsNotOverridden() {
        assertEquals(List.of(), guardrails(SameSignatureTools.class));
    }

    @Test
    void theSuperclassesPrecedeTheInterfaces() {
        assertEquals(List.of(First.class), guardrails(ClassTools.class));
    }

    @Test
    void anInterfaceOfTheToolClassGuardsAMethodOfItsSuperclass() {
        assertEquals(List.of(First.class), guardrails(GuardedTools.class));
        assertEquals(List.of(), guardrails(UnguardedTools.class));
    }

    @Test
    void theParameterOfAGenericMethodIsTheTypeArgument() {
        assertEquals(List.of(First.class), guardrails(GenericTools.class));
    }

    static class PrivateMethod {
        @ToolInputGuardrails(First.class)
        private String act(String input) {
            return input;
        }
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class SameSignatureTools extends PrivateMethod {
        @Tool
        String act(String input) {
            return input;
        }
    }

    @ToolInputGuardrails(First.class)
    static class Grandparent {
    }

    static class Parent extends Grandparent {
    }

    @ToolInputGuardrails(Second.class)
    interface GuardedType {
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class ClassTools extends Parent implements GuardedType {
        @Tool
        String act(String input) {
            return input;
        }
    }

    interface GuardedMethod {
        @ToolInputGuardrails(First.class)
        String act(String input);
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class UnguardedTools {
        @Tool
        public String act(String input) {
            return input;
        }
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class GuardedTools extends UnguardedTools implements GuardedMethod {
    }

    interface GenericMethod<T> {
        @ToolInputGuardrails(First.class)
        String act(T input);
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class GenericTools implements GenericMethod<String> {
        @Tool
        @Override
        public String act(String input) {
            return input;
        }
    }

    static class First implements ToolInputGuardrail {
        @Override
        public ToolInputGuardrailResult validate(ToolInputGuardrailRequest request) {
            return success();
        }
    }

    static class Second extends First {
    }
}
