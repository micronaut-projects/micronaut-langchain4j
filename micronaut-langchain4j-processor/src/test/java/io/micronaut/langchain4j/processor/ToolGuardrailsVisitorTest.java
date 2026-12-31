package io.micronaut.langchain4j.processor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import dev.langchain4j.service.guardrail.ToolInputGuardrails;
import dev.langchain4j.service.guardrail.ToolOutputGuardrails;
import io.micronaut.annotation.processing.test.AbstractTypeElementSpec;
import io.micronaut.core.annotation.AnnotationMetadata;
import io.micronaut.inject.BeanDefinition;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ToolGuardrailsVisitorTest extends AbstractTypeElementSpec {

    @Test
    void theNearestSuperclassPrecedesTheInterfaces() {
        BeanDefinition<?> tools = tools("""
            @ToolInputGuardrails(First.class)
            class Grandparent {
            }

            class Parent extends Grandparent implements Typed {
            }

            @ToolInputGuardrails(Second.class)
            interface Typed extends Base {
            }

            @ToolOutputGuardrails(Out.class)
            interface Base {
            }

            @Singleton
            class Tools extends Parent implements Typed {
                @Tool
                String act(String input) {
                    return input;
                }
            }
            """);
        assertInput(tools, "First");
        assertArrayEquals(new String[] {"test.Out"}, tools.stringValues(ToolOutputGuardrails.class));
        assertInput(method(tools));
    }

    @Test
    void ownGuardrailsAreKept() {
        BeanDefinition<?> tools = tools("""
            @ToolInputGuardrails(First.class)
            interface Typed {
                @ToolInputGuardrails(First.class)
                String act(String input);
            }

            @Singleton
            @ToolInputGuardrails(Second.class)
            class Tools implements Typed {
                @Tool
                @ToolInputGuardrails(Second.class)
                public String act(String input) {
                    return input;
                }
            }
            """);
        assertInput(tools, "Second");
        assertInput(method(tools), "Second");
    }

    @Test
    void anInterfaceOfTheToolClassGuardsAMethodOfItsSuperclass() {
        assertInput(method(tools("""
            class Implementation {
                @Tool
                public String act(String[] input) {
                    return "";
                }
            }

            interface Guarded {
                @ToolInputGuardrails(First.class)
                String act(String[] input);
            }

            @Singleton
            class Tools extends Implementation implements Guarded {
            }
            """)), "First");
    }

    @Test
    void aGenericMethodIsOverridden() {
        assertInput(method(tools("""
            interface Guarded<T> {
                @ToolInputGuardrails(First.class)
                String act(T input);
            }

            @Singleton
            class Tools implements Guarded<String> {
                @Tool
                public String act(String input) {
                    return input;
                }
            }
            """)), "First");
    }

    @Test
    void protectedAndPackagePrivateMethodsAreOverridden() {
        for (String modifier : new String[] {"protected", ""}) {
            assertInput(method(tools("""
                class Parent {
                    @ToolInputGuardrails(First.class)
                    %s String act(String input) {
                        return input;
                    }
                }

                @Singleton
                class Tools extends Parent {
                    @Tool
                    @Override
                    public String act(String input) {
                        return input;
                    }
                }
                """.formatted(modifier))), "First");
        }
    }

    @Test
    void privateMethodsAndOverloadsAreNotOverridden() {
        assertInput(method(tools("""
            class Parent {
                @ToolInputGuardrails(First.class)
                private String act(String input) {
                    return input;
                }

                @ToolInputGuardrails(First.class)
                public String act(int input) {
                    return "";
                }
            }

            @Singleton
            class Tools extends Parent {
                @Tool
                public String act(String input) {
                    return input;
                }
            }
            """)));
    }

    private BeanDefinition<?> tools(String types) {
        return buildBeanDefinition("test.Tools", """
            package test;

            import dev.langchain4j.agent.tool.Tool;
            import dev.langchain4j.guardrail.*;
            import dev.langchain4j.service.guardrail.*;
            import jakarta.inject.Singleton;

            %s

            class First implements ToolInputGuardrail {
                @Override
                public ToolInputGuardrailResult validate(ToolInputGuardrailRequest request) {
                    return success();
                }
            }

            class Second extends First {
            }

            class Out implements ToolOutputGuardrail {
                @Override
                public ToolOutputGuardrailResult validate(ToolOutputGuardrailRequest request) {
                    return success();
                }
            }
            """.formatted(types));
    }

    private static AnnotationMetadata method(BeanDefinition<?> tools) {
        return tools.getExecutableMethods().stream()
            .filter(method -> method.hasAnnotation("dev.langchain4j.agent.tool.Tool"))
            .findFirst().orElseThrow()
            // without the annotations of the class
            .getAnnotationMetadata().getDeclaredMetadata();
    }

    private static void assertInput(AnnotationMetadata metadata, String... guardrails) {
        assertArrayEquals(Arrays.stream(guardrails).map(name -> "test." + name).toArray(),
            metadata.stringValues(ToolInputGuardrails.class));
    }
}
