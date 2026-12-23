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
import io.micronaut.context.BeanRegistration;
import io.micronaut.context.ConfigurableBeanContext;
import io.micronaut.context.Qualifier;
import io.micronaut.context.annotation.EachBean;
import io.micronaut.context.annotation.EachProperty;
import io.micronaut.context.annotation.Parameter;
import io.micronaut.context.annotation.Property;
import io.micronaut.context.annotation.Value;
import io.micronaut.context.event.BeanCreatedEventListener;
import io.micronaut.context.event.BeanInitializedEventListener;
import io.micronaut.context.exceptions.NonUniqueBeanException;
import io.micronaut.core.annotation.AnnotationMetadata;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.type.Argument;
import io.micronaut.inject.BeanConfiguration;
import io.micronaut.inject.BeanDefinition;
import io.micronaut.inject.BeanDefinitionReference;
import io.micronaut.inject.FieldInjectionPoint;
import io.micronaut.inject.MethodInjectionPoint;
import io.micronaut.inject.qualifiers.Qualifiers;
import org.jspecify.annotations.Nullable;

import java.lang.annotation.Annotation;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Stream;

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
 * @since 2.5.0
 */
@Internal
final class ApplicationListeners {

    private static final List<Class<?>> LISTENER_TYPES = List.of(BeanCreatedEventListener.class, BeanInitializedEventListener.class);

    // the maps the context creates to collect beans into, as its processor knows them
    private static final Set<Class<?>> COLLECTED_MAPS = Set.of(Map.class, HashMap.class, LinkedHashMap.class, TreeMap.class);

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
        Set<BeanDefinition<?>> received = new LinkedHashSet<>();
        for (Argument<?> argument : injected(definition)) {
            for (BeanDefinition<?> candidate : resolve(argument, definition)) {
                if (!isOfApplication(candidate)) {
                    received.add(candidate);
                }
            }
        }
        return List.copyOf(received);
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
                for (BeanDefinition<?> candidate : resolve(argument, receiver)) {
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
     * The definitions of the beans an argument of a bean receives, selected as the context selects them as it injects
     * the argument, with the qualifier the argument declares, or, for {@code @Parameter}, that of the bean it creates:
     * the bean an {@code @EachBean} bean is made for, of its own qualifier; the one bean the context selects for any
     * other, a primary bean, an iterable or a sorted map for instance; every bean of the full type of the elements of a
     * collection, an array or a stream, type arguments included, and of what registrations register; and for a map the
     * context collects beans into, the map bean it injects as it is, or else every bean of the type of its values. The
     * name or index an {@code @EachProperty} or {@code @EachBean} bean receives as a {@code @Parameter} is not a bean.
     */
    private Collection<? extends BeanDefinition<?>> resolve(Argument<?> argument, BeanDefinition<?> receiver) {
        boolean parameter = argument.getAnnotationMetadata().hasAnnotation(Parameter.class);
        if (parameter && isFromConfigurationPath(argument) && !isIteratedBy(argument, receiver)) {
            return List.of();
        }
        Qualifier<?> qualifier = parameter ? receiver.getDeclaredQualifier() : Qualifiers.forArgument(argument);
        if ((parameter || qualifier == null) && isIteratedBy(argument, receiver)) {
            return iterated(argument.getType(), receiver.getDeclaredQualifier());
        }
        Class<?> element = injectedType(argument);
        if (qualifier == null && isInnerConfiguration(element, receiver)) {
            return iterated(element, receiver.getDeclaredQualifier());
        }
        return classified(argument, element, qualifier);
    }

    /**
     * The definitions of the beans an argument receives with a qualifier, as the processor of the context classifies
     * what the argument is: beans collected into a collection, an array, a map or a stream, the bean a registration
     * registers, or a single bean.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Collection<? extends BeanDefinition<?>> classified(Argument<?> argument, Class<?> element, @Nullable Qualifier qualifier) {
        Class<?> type = argument.getType();
        if (argument.isArray() || Collection.class.isAssignableFrom(type)) {
            Argument<?> elements = argument.isArray()
                ? argument.getFirstTypeVariable().filter(parameter -> parameter.getType() == element).orElse((Argument) Argument.of(element))
                : argument.getFirstTypeVariable().orElse(null);
            if (elements == null || elements.isPrimitive()) {
                return selected(argument, qualifier);
            }
            return beanContext.getBeanDefinitions((Argument) registered(elements), qualifier);
        }
        // when whether the context collects beans into a map is not known, what it receives when it does includes the map
        // bean it would otherwise receive as such, which comes first for a key that is not a name
        if (isCollectedMap(argument) || isMaybeCollectedMap(argument)) {
            return mapSources(argument, qualifier);
        }
        if (Stream.class.isAssignableFrom(type)) {
            return beanContext.getBeanDefinitions((Argument) argument.getFirstTypeVariable().orElse(Argument.OBJECT_ARGUMENT), qualifier);
        }
        if (BeanRegistration.class.isAssignableFrom(type)) {
            return selected(registered(argument), qualifier);
        }
        return selected(argument.isWrapperType() ? argument.getWrappedType() : argument, qualifier);
    }

    /**
     * Whether a configuration receives a configuration nested in it, which the context resolves with the qualifier of
     * the path of the configuration that receives it, such as its name.
     */
    private boolean isInnerConfiguration(Class<?> type, BeanDefinition<?> receiver) {
        Class<?> enclosing = type.getEnclosingClass();
        return receiver.isConfigurationProperties() && enclosing != null && enclosing.isAssignableFrom(receiver.getBeanType())
            && beanContext.getBeanDefinitions(type).stream().anyMatch(BeanDefinition::isConfigurationProperties);
    }

    /**
     * Whether the context collects beans into a map an argument receives, as its processor decides: a map of one of the
     * types it creates, keyed by the names of the beans, or by an enum naming the beans of an iterable type. Any other
     * map, a sorted map for instance, is a bean of its own.
     */
    private boolean isCollectedMap(Argument<?> argument) {
        Class<?> type = argument.getType();
        Argument<?>[] parameters = argument.getTypeParameters();
        if (!COLLECTED_MAPS.contains(type) || parameters.length != 2) {
            return false;
        }
        Class<?> key = parameters[0].getType();
        return CharSequence.class.isAssignableFrom(key) || key.isEnum() && isNamedByKey(parameters[1].getType());
    }

    /**
     * Whether the context may collect beans into a map keyed by an enum, though what was generated for the type of its
     * values cannot tell: a disabled bean configuration the type belongs to leaves out its metadata, which may hold a
     * stereotype the class does not retain at runtime.
     */
    private boolean isMaybeCollectedMap(Argument<?> argument) {
        Argument<?>[] parameters = argument.getTypeParameters();
        return COLLECTED_MAPS.contains(argument.getType()) && parameters.length == 2 && parameters[0].getType().isEnum()
            && isInDisabledConfiguration(parameters[1].getType());
    }

    private boolean isInDisabledConfiguration(Class<?> type) {
        for (String name = type.getPackageName(); !name.isEmpty(); name = name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : "") {
            Optional<BeanConfiguration> configuration = beanContext.findBeanConfiguration(name);
            if (configuration.isPresent() && !configuration.get().isEnabled(beanContext)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether the beans of a type are named by a key of their own, as the processor decides from the type itself, whether
     * any is configured or not: the type is an {@code @EachProperty} or {@code @EachBean} type, and no type it is nested
     * in is one, whose beans it would be named after as well.
     */
    private boolean isNamedByKey(Class<?> type) {
        if (!isIterableType(type)) {
            return false;
        }
        for (Class<?> enclosing = type.getEnclosingClass(); enclosing != null; enclosing = enclosing.getEnclosingClass()) {
            if (isIterableType(enclosing)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether a type is annotated with {@code @EachProperty} or {@code @EachBean}, as the metadata generated for it
     * tells, or as the class does at runtime, itself or through an annotation it is annotated with.
     */
    private boolean isIterableType(Class<?> type) {
        // the metadata generated for the class sees a stereotype it does not retain at runtime, whether any of its beans
        // is configured or not, as a reference stands for the definition itself rather than for its configured beans;
        // that of a bean a factory produces is of the method, which the processor does not look at
        for (BeanDefinitionReference<?> reference : beanContext.getBeanDefinitionReferences()) {
            if (reference.getBeanType() == type && reference.isPresent()) {
                BeanDefinition<?> definition = reference.load();
                AnnotationMetadata metadata = definition.getAnnotationMetadata();
                if (definition.getDeclaringType().filter(declaring -> declaring != type).isEmpty()
                    && (metadata.hasDeclaredStereotype(EachProperty.class) || metadata.hasDeclaredStereotype(EachBean.class))) {
                    return true;
                }
            }
        }
        Set<Class<?>> visited = new LinkedHashSet<>();
        Deque<Annotation> pending = new ArrayDeque<>(List.of(type.getDeclaredAnnotations()));
        while (!pending.isEmpty()) {
            Class<? extends Annotation> annotation = pending.poll().annotationType();
            if (annotation == EachProperty.class || annotation == EachBean.class) {
                return true;
            }
            if (visited.add(annotation)) {
                pending.addAll(List.of(annotation.getDeclaredAnnotations()));
            }
        }
        return false;
    }

    /**
     * The beans a registration, or the elements of a collection of registrations, are those of its type argument.
     */
    private static Argument<?> registered(Argument<?> argument) {
        return BeanRegistration.class.isAssignableFrom(argument.getType())
            ? argument.getFirstTypeVariable().orElse(Argument.OBJECT_ARGUMENT)
            : argument;
    }

    /**
     * Whether a {@code @Parameter} argument receives a value of the path of the configuration the bean is made for,
     * rather than a bean: its name, as a string or an enum, or its index, as a number.
     */
    private static boolean isFromConfigurationPath(Argument<?> argument) {
        Class<?> type = argument.getWrapperType();
        return CharSequence.class.isAssignableFrom(type) || Enum.class.isAssignableFrom(type) || Number.class.isAssignableFrom(type);
    }

    /**
     * Whether an argument receives the bean an {@code @EachBean} bean is made for.
     */
    private static boolean isIteratedBy(Argument<?> argument, BeanDefinition<?> receiver) {
        return receiver.getAnnotationMetadata().classValue(EachBean.class)
            .filter(iterated -> iterated == argument.getType())
            .isPresent();
    }

    /**
     * The definitions of the bean an {@code @EachBean} bean is made for: those of its qualifier, or every one of the type
     * when none has it.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Collection<? extends BeanDefinition<?>> iterated(Class<?> type, @Nullable Qualifier<?> qualifier) {
        if (qualifier != null) {
            Collection<? extends BeanDefinition<?>> qualified = beanContext.getBeanDefinitions((Class) type, (Qualifier) qualifier);
            if (!qualified.isEmpty()) {
                return qualified;
            }
        }
        return beanContext.getBeanDefinitions(type);
    }

    /**
     * The definition of the one bean the context selects for an argument, or every candidate when it cannot select one,
     * as it would not inject the argument either.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Collection<? extends BeanDefinition<?>> selected(Argument<?> argument, @Nullable Qualifier qualifier) {
        try {
            BeanDefinition<?> found = (BeanDefinition<?>) beanContext.findBeanDefinition((Argument) argument, qualifier).orElse(null);
            return found == null ? List.of() : List.of(found);
        } catch (NonUniqueBeanException e) {
            return beanContext.getBeanDefinitions((Argument) argument, qualifier);
        }
    }

    /**
     * What a map receives: a map bean, such as one a factory supplies, which the context injects as it is, of the type
     * of the map when its keys are not the names of beans, or else keyed by the names; or else every bean of the type
     * of its values.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Collection<? extends BeanDefinition<?>> mapSources(Argument<?> argument, @Nullable Qualifier qualifier) {
        Argument<?>[] parameters = argument.getTypeParameters();
        if (!parameters[0].getType().isAssignableFrom(String.class)) {
            Collection<? extends BeanDefinition<?>> supplied = selected(argument, qualifier);
            if (!supplied.isEmpty()) {
                return supplied;
            }
        }
        Collection<? extends BeanDefinition<?>> supplied = selected(Argument.mapOf(Argument.STRING, parameters[1]), qualifier);
        if (!supplied.isEmpty()) {
            return supplied;
        }
        return beanContext.getBeanDefinitions((Argument) parameters[1], qualifier);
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
