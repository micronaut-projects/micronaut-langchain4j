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
package io.micronaut.langchain4j.dev;

import io.micronaut.context.BeanContext;
import io.micronaut.context.BeanDependencyGraph;
import io.micronaut.context.ConfigurableBeanContext;
import io.micronaut.context.Qualifier;
import io.micronaut.context.annotation.Parameter;
import io.micronaut.context.annotation.Property;
import io.micronaut.context.annotation.Value;
import io.micronaut.context.event.BeanCreatedEventListener;
import io.micronaut.context.event.BeanInitializedEventListener;
import io.micronaut.core.annotation.AnnotationMetadata;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.type.Argument;
import io.micronaut.inject.BeanDefinition;
import io.micronaut.inject.FieldInjectionPoint;
import io.micronaut.inject.MethodInjectionPoint;
import io.micronaut.inject.qualifiers.Qualifiers;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The listeners of the application that customize beans as the context creates or initializes them. What such a
 * listener gives a bean, a listener or a client given to a model builder for instance, is not
 * injected, so the context does not see it as it decides what a restart retains: a retained model would keep running
 * it after the restart replaced its class, and keep the retired generation reachable. A bean made from a bean such a
 * listener applies to is therefore not retained, whatever the listener did, rather than the objects LangChain4j built
 * from it being read.
 *
 * <p>Read once, from the definitions of the context, as the context stops for a restart, and as the next generation
 * starts, for the beans it adopted.</p>
 *
 * @author graemerocher
 * @since 2.4.0
 */
@Internal
final class ApplicationListeners {

    private static final List<Class<?>> LISTENER_TYPES = List.of(BeanCreatedEventListener.class, BeanInitializedEventListener.class);

    private final BeanContext beanContext;
    private final Predicate<Class<?>> isApplicationClass;
    private final List<Listener> listeners;

    /**
     * @param beanContext The context
     * @param isApplicationClass Whether a class is of the application, which the restart replaces
     */
    ApplicationListeners(BeanContext beanContext, Predicate<Class<?>> isApplicationClass) {
        this.beanContext = beanContext;
        this.isApplicationClass = isApplicationClass;
        List<Listener> found = new ArrayList<>();
        for (Class<?> listenerType : LISTENER_TYPES) {
            for (BeanDefinition<?> definition : beanContext.getBeanDefinitions(listenerType)) {
                // a listener a factory of the application produces, a lambda for instance, is typed by the interface
                if (isOfApplication(definition)) {
                    List<Argument<?>> arguments = definition.getTypeArguments(listenerType);
                    found.add(new Listener(definition.getBeanType(), arguments.isEmpty() ? Object.class : arguments.get(0).getType()));
                }
            }
        }
        this.listeners = List.copyOf(found);
    }

    /**
     * Why the bean of a definition is not to be kept across a restart: it was made from a bean of the application, or a
     * listener of the application applies to it or to a bean it was made from. The beans it was made from are those it
     * received, and those they received, as the dependency graph of the context records them, or as their definitions
     * declare them when it records none.
     *
     * @param definition The definition
     * @return The bean of the application, or what the listener applies to, for the log, or null when there is none
     */
    @Nullable String customizing(BeanDefinition<?> definition) {
        return customizing(definition, recorded(definition));
    }

    /**
     * Why a bean the context adopted from the previous generation is to be created again: as {@link #customizing}, from
     * the beans its definition, and theirs, declare, which a listener the new generation adds, or the first chat model
     * listener it adds, apply to. What the context records of a bean it adopted is what the previous generation made it
     * from, not what this one would give it.
     *
     * @param definition The definition of the adopted bean
     * @return The bean of the application, or what the listener applies to, for the log, or null when there is none
     */
    @Nullable String customizingAdopted(BeanDefinition<?> definition) {
        return customizing(definition, declared(definition));
    }

    /**
     * The beans of the libraries the bean of a definition receives itself, as its definition declares them, such as the
     * builder of a model: a restart that retains the bean retains those of them that are singletons with it.
     *
     * @param definition The definition
     * @return The definitions of the beans it receives
     */
    List<BeanDefinition<?>> received(BeanDefinition<?> definition) {
        List<BeanDefinition<?>> received = new ArrayList<>();
        for (Argument<?> argument : injected(definition)) {
            for (BeanDefinition<?> candidate : resolve(argument, injectedType(argument), definition)) {
                if (!isOfApplication(candidate)) {
                    received.add(candidate);
                }
            }
        }
        return received;
    }

    private @Nullable String customizing(BeanDefinition<?> definition, MadeFrom madeFrom) {
        for (BeanDefinition<?> bean : madeFrom.beans()) {
            // a bean of the application it received, a chat model listener in the list a configuration injects for
            // instance, which a restart replaces: the previous generation would not have retained it had it been there
            if (bean != definition && isOfApplication(bean)) {
                return "it is made from the bean " + bean.getBeanType().getName() + " of the application";
            }
        }
        for (Class<?> type : madeFrom.types()) {
            for (Listener listener : listeners) {
                if (listener.listened().isAssignableFrom(type)) {
                    return "the listener " + listener.type().getName() + " of the application customizes the " + type.getName() + " it is made from";
                }
            }
        }
        return null;
    }

    private boolean isOfApplication(BeanDefinition<?> definition) {
        // a bean a factory of the application produces is typed by what it returns: its definition, and the factory
        // that declares it, are of the application
        return isApplicationClass.test(definition.getBeanType())
            || isApplicationClass.test(definition.getClass())
            || definition.getDeclaringType().filter(isApplicationClass).isPresent();
    }

    /**
     * The beans the bean of a definition was actually made from, as the dependency graph of the context records them, or
     * those its definition declares when it records none.
     */
    private MadeFrom recorded(BeanDefinition<?> definition) {
        BeanDependencyGraph graph = beanContext instanceof ConfigurableBeanContext configurable ? configurable.findDependencyGraph().orElse(null) : null;
        Set<BeanDefinition<?>> recorded = graph == null ? Set.of() : graph.transitiveDependenciesOf(definition);
        if (recorded.isEmpty()) {
            return declared(definition);
        }
        Set<Class<?>> types = new LinkedHashSet<>();
        types.add(definition.getBeanType());
        for (BeanDefinition<?> dependency : recorded) {
            types.add(dependency.getBeanType());
        }
        return new MadeFrom(types, recorded);
    }

    /**
     * The beans the bean of a definition is created with, followed through the definitions: their constructors, injected
     * methods and fields, resolved with the qualifier of the bean that receives them, as an @EachBean model receives the
     * builder of its own name, and the elements of what they receive in a collection, such as listeners.
     */
    private MadeFrom declared(BeanDefinition<?> definition) {
        Set<Class<?>> types = new LinkedHashSet<>();
        types.add(definition.getBeanType());
        Set<BeanDefinition<?>> visited = new LinkedHashSet<>();
        visited.add(definition);
        Deque<BeanDefinition<?>> pending = new ArrayDeque<>(List.of(definition));
        while (!pending.isEmpty()) {
            BeanDefinition<?> receiver = pending.poll();
            for (Argument<?> argument : injected(receiver)) {
                Class<?> type = injectedType(argument);
                types.add(type);
                for (BeanDefinition<?> candidate : resolve(argument, type, receiver)) {
                    if (visited.add(candidate)) {
                        types.add(candidate.getBeanType());
                        pending.add(candidate);
                    }
                }
            }
        }
        return new MadeFrom(types, visited);
    }

    /**
     * What a definition receives: the arguments of its constructor, or factory method, of its injected methods, and its
     * injected fields.
     */
    private static List<Argument<?>> injected(BeanDefinition<?> definition) {
        List<Argument<?>> arguments = new ArrayList<>(List.of(definition.getConstructor().getArguments()));
        for (MethodInjectionPoint<?, ?> method : definition.getInjectedMethods()) {
            arguments.addAll(List.of(method.getArguments()));
        }
        for (FieldInjectionPoint<?, ?> field : definition.getInjectedFields()) {
            arguments.add(field.asArgument());
        }
        // a value bound from the configuration, such as the base URL of a model, is not a bean
        arguments.removeIf(ApplicationListeners::isBoundFromConfiguration);
        return arguments;
    }

    private static boolean isBoundFromConfiguration(Argument<?> argument) {
        AnnotationMetadata metadata = argument.getAnnotationMetadata();
        return metadata.hasStereotype(Property.class) || metadata.hasStereotype(Value.class);
    }

    /**
     * The type of the beans an argument receives: that of its elements for a collection, an array or an optional, and
     * that of its values for a map.
     */
    private static Class<?> injectedType(Argument<?> argument) {
        if (argument.isArray()) {
            return argument.getType().getComponentType();
        }
        Argument<?>[] parameters = argument.getTypeParameters();
        if (Map.class.isAssignableFrom(argument.getType())) {
            return parameters.length == 2 ? parameters[1].getType() : argument.getType();
        }
        if (argument.isContainerType() || argument.isOptional()) {
            return parameters.length == 1 ? parameters[0].getType() : argument.getType();
        }
        return argument.getType();
    }

    /**
     * The definitions an argument of a bean resolves to: those of the qualifier the argument declares, and only those;
     * for {@code @Parameter}, which the context resolves with the qualifier of the bean it creates, or with a value of
     * it, such as the name of an {@code @EachProperty} configuration, those of that qualifier, and only those; for a
     * collection, an array or a map, which receive every bean of their type, every one of its type, whatever the
     * qualifier of the bean that receives it; and otherwise those of that qualifier. A map bean, which a map receives
     * as it is in place of the beans of its values, is included too: the beans are looked up by class, not by the type
     * arguments of the map, so that the beans of its values are not left out.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private List<BeanDefinition<?>> resolve(Argument<?> argument, Class<?> type, BeanDefinition<?> receiver) {
        boolean parameter = argument.getAnnotationMetadata().hasAnnotation(Parameter.class);
        Qualifier<?> declared = parameter ? receiver.getDeclaredQualifier() : Qualifiers.forArgument(argument);
        List<BeanDefinition<?>> resolved = new ArrayList<>();
        if (declared != null) {
            resolved.addAll(qualified(type, declared));
        } else if (receivesEvery(argument)) {
            resolved.addAll(beanContext.getBeanDefinitions(type));
        } else {
            resolved.addAll(candidates(type, receiver.getDeclaredQualifier()));
        }
        if (Map.class.isAssignableFrom(argument.getType())) {
            resolved.addAll(declared == null
                ? beanContext.getBeanDefinitions((Argument) argument)
                : beanContext.getBeanDefinitions((Argument) argument, (Qualifier) declared));
        }
        return resolved;
    }

    /**
     * Whether an argument receives every bean of its type: a collection, an array or a map does.
     */
    private static boolean receivesEvery(Argument<?> argument) {
        return argument.isArray() || Iterable.class.isAssignableFrom(argument.getType()) || Map.class.isAssignableFrom(argument.getType());
    }

    /**
     * The definitions an argument resolves to: those of the qualifier of the bean that receives it, or every one of its
     * type when none has that qualifier, such as a configuration all the beans of a provider share.
     */
    private Collection<? extends BeanDefinition<?>> candidates(Class<?> type, @Nullable Qualifier<?> qualifier) {
        if (qualifier != null) {
            Collection<? extends BeanDefinition<?>> qualified = qualified(type, qualifier);
            if (!qualified.isEmpty()) {
                return qualified;
            }
        }
        return beanContext.getBeanDefinitions(type);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Collection<? extends BeanDefinition<?>> qualified(Class<?> type, Qualifier<?> qualifier) {
        return beanContext.getBeanDefinitions((Class) type, (Qualifier) qualifier);
    }

    /**
     * A listener of the application, and the type of the beans it listens to.
     *
     * @param type The class of the listener
     * @param listened The type it listens to
     */
    private record Listener(Class<?> type, Class<?> listened) {
    }

    /**
     * What a bean was made from.
     *
     * @param types The types of the beans, and of what they received
     * @param beans The definitions of the beans
     */
    private record MadeFrom(Set<Class<?>> types, Set<BeanDefinition<?>> beans) {
    }
}
