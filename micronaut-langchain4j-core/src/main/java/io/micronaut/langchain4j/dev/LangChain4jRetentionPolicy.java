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
import io.micronaut.context.BeanLocator;
import io.micronaut.context.BeanProvider;
import io.micronaut.context.BeanRegistration;
import io.micronaut.context.ConfigurableBeanContext;
import io.micronaut.context.Qualifier;
import io.micronaut.context.WatchableBeanContext;
import io.micronaut.context.annotation.Retain;
import io.micronaut.context.env.DevelopmentActive;
import io.micronaut.context.event.ApplicationEventListener;
import io.micronaut.context.event.ApplicationEventPublisher;
import io.micronaut.context.event.ShutdownEvent;
import io.micronaut.context.exceptions.NonUniqueBeanException;
import io.micronaut.context.reload.BeanRetentionPolicy;
import io.micronaut.context.reload.RetainingBeanContext;
import io.micronaut.core.annotation.AnnotationMetadata;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.type.Argument;
import io.micronaut.core.value.PropertyResolver;
import io.micronaut.inject.BeanDefinition;
import io.micronaut.inject.BeanIdentifier;
import io.micronaut.inject.FieldInjectionPoint;
import io.micronaut.inject.MethodInjectionPoint;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Predicate;

/**
 * Refuses to retain a LangChain4j model or embedding store across a development restart when it may hold what the
 * restart does not keep. The factories generated for a provider, whatever its package, and the handwritten Bedrock
 * Titan one, mark the models and stores they produce with {@link Retain} and {@link RetainedByLangChain4j}, which this
 * policy checks. The context checks what the bean received through injection, and what the
 * configuration beans and builders it was made from received; it cannot see what a listener of the application gave
 * one of those beans as the context created it, such as a chat model listener added to a model builder, which is not
 * injected.
 *
 * <p>This policy decides from what the context knows of how the bean was made: its definition, the definitions of the
 * beans it was made from, as the dependency graph records them, and the listeners of the context. It never reads the
 * objects LangChain4j built. It refuses a bean of this module that is made from:</p>
 *
 * <ul>
 *     <li>a bean that a {@code BeanCreatedEventListener} or {@code BeanInitializedEventListener} of the application
 *     applies to, such as its builder or its configuration, whatever the listener gave it;</li>
 *     <li>a bean that received the context, a provider, the environment or the event publisher, which resolve through
 *     the stopped context, such as the Micronaut HTTP client builder of LangChain4j, which the providers use by
 *     default. The context refuses such a bean too, with a warning on every restart; it is refused here, first, and
 *     said at debug level, since it is how the models are made by default.</li>
 * </ul>
 *
 * <p>What LangChain4j itself loads from the application, such as a service provider the application declares, is not
 * seen.</p>
 *
 * <p>A listener the stopping generation does not have, one the next generation adds, is not seen as it stops: the next
 * generation creates again, as it starts, a bean it adopted that such a listener customizes
 * ({@link #recreateCustomizedRetained(WatchableBeanContext, List)}).</p>
 *
 * <p>It abstains on any other bean. It runs in development mode only, as a context stops for a restart, and never on
 * a request.</p>
 *
 * @author graemerocher
 * @since 2.5.0
 */
@Internal
@Singleton
@DevelopmentActive
final class LangChain4jRetentionPolicy implements BeanRetentionPolicy, ApplicationEventListener<ShutdownEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(LangChain4jRetentionPolicy.class);
    /**
     * The beans of this module that a context retained as it stopped, which the next generation checks: each held
     * weakly, so that one no context adopted does not keep its generation reachable.
     */
    private static final Queue<Candidate> RETAINED = new ConcurrentLinkedQueue<>();
    private static final Class<?>[] CONTEXT_BOUND = {
        BeanLocator.class,
        BeanProvider.class,
        jakarta.inject.Provider.class,
        PropertyResolver.class,
        ApplicationEventPublisher.class
    };

    private final BeanContext beanContext;
    private final Predicate<Class<?>> isApplicationClass;
    private @Nullable ApplicationListeners listeners;
    // guarded by this: the beans this policy left to the context as it stops, which it may retain
    private final List<Candidate> abstained = new ArrayList<>();

    /**
     * @param beanContext The context, whose definitions, listeners and dependency graph tell how a bean was made
     */
    @Inject
    LangChain4jRetentionPolicy(BeanContext beanContext) {
        this(beanContext, runtimeClassPredicate().negate());
    }

    /**
     * @param beanContext The context
     * @param isApplicationClass Whether a class is of the application, which the restart replaces
     */
    LangChain4jRetentionPolicy(BeanContext beanContext, Predicate<Class<?>> isApplicationClass) {
        this.beanContext = beanContext;
        this.isApplicationClass = isApplicationClass;
    }

    @Override
    public Decision decide(BeanRegistration<?> registration) {
        BeanDefinition<?> definition = registration.getBeanDefinition();
        if (definition == null || !isRetainedByThisModule(definition)) {
            return Decision.ABSTAIN;
        }
        String reason = listeners().customizing(definition);
        if (reason == null) {
            reason = contextBound(definition);
        }
        if (reason == null) {
            // the next generation checks it against its own listeners, should the context retain it
            synchronized (this) {
                abstained.add(new Candidate(new WeakReference<>(registration.bean()), new WeakReference<>(registration.getIdentifier()), new WeakReference<>(definition.getBeanType())));
            }
            return Decision.ABSTAIN;
        }
        if (LOG.isDebugEnabled()) {
            LOG.debug("Not retaining [{}] across the restart: {}", registration.bean(), reason);
        }
        return Decision.REFUSE;
    }

    /**
     * Records, as the context stops, which of the beans this policy left to it the context retains: the next generation
     * checks those it adopted. The first question to the context decides what it retains, as it asks the policies, so
     * what this policy left to it is known once it has answered.
     *
     * @param event The stop of the context
     */
    @Override
    public void onApplicationEvent(ShutdownEvent event) {
        if (!(beanContext instanceof RetainingBeanContext retaining)) {
            return;
        }
        // decides, when no listener asked before: false when the stop retains nothing, as on a close
        retaining.isRetainedOnStop(this);
        List<Candidate> left;
        synchronized (this) {
            left = List.copyOf(abstained);
            abstained.clear();
        }
        for (Candidate candidate : left) {
            Object bean = candidate.bean().get();
            if (bean != null && retaining.isRetainedOnStop(bean)) {
                // retained again: it replaces what an earlier generation recorded of the same registration
                BeanIdentifier identifier = candidate.identifier().get();
                RETAINED.removeIf(recorded -> recorded.identifier().get() == identifier);
                RETAINED.add(candidate);
            }
        }
    }

    /**
     * Creates again, as a generation starts, the models and stores it adopted from the previous one that a listener of
     * the application customizes, or that are made from a bean of the application, such as a chat model listener the
     * configuration of a model injects: the previous generation would have refused to retain them had it seen that
     * listener or bean, so it is new in this one, and the bean never received what it gives. They are the beans the
     * previous generation retained that this policy left to it, which this context adopted, as they are or wrapped by
     * the listeners of either generation; any other is left alone.
     *
     * @param context The context of the generation that starts
     * @param adopted The registrations of the beans this context adopted, which hold them as its listeners left them
     * @return The beans created again, for the log
     */
    static List<String> recreateCustomizedRetained(WatchableBeanContext context, List<BeanRegistration<?>> adopted) {
        if (adopted.isEmpty()) {
            return List.of();
        }
        ApplicationListeners listeners = new ApplicationListeners(context, runtimeClassPredicate().negate());
        List<String> recreated = new ArrayList<>();
        for (BeanRegistration<?> registration : adopted) {
            String reason = listeners.customizingAdopted(registration.getBeanDefinition());
            if (reason != null && recreate(context, registration, listeners)) {
                recreated.add(registration.getIdentifier().getName());
                if (LOG.isDebugEnabled()) {
                    LOG.debug("Created [{}] again, which the restart retained: {}", registration.bean(), reason);
                }
            }
        }
        return recreated;
    }

    /**
     * Creates an adopted bean again, after the singletons it receives itself, which the restart retained with it, such as
     * the builder of a named model, which holds what the previous generation gave it: those are created again first,
     * from the current state, and the bean with them, as one of their dependents, or else on its own.
     */
    private static boolean recreate(WatchableBeanContext context, BeanRegistration<?> registration, ApplicationListeners listeners) {
        for (BeanDefinition<?> received : listeners.received(registration.getBeanDefinition())) {
            recreateHeld(context, received);
        }
        BeanIdentifier identifier = registration.getIdentifier();
        for (BeanRegistration<?> active : context.getActiveBeanRegistrations(registration.getBeanDefinition().getBeanType())) {
            if (active.getIdentifier() == identifier) {
                return context.recreate(registration.bean());
            }
        }
        // destroyed as a dependent of what it receives: created again when next requested
        return true;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void recreateHeld(WatchableBeanContext context, BeanDefinition<?> definition) {
        try {
            context.recreate((Argument) Argument.of(definition.getBeanType()), (Qualifier) definition.getDeclaredQualifier());
        } catch (NonUniqueBeanException e) {
            // several singletons of its type and qualifier, a prototype for instance, which the restart did not retain
            LOG.trace("Not recreating [{}]: {}", definition, e.getMessage());
        }
    }

    /**
     * The beans the previous generation retained that this policy left to it, which a context adopted: those its
     * singletons are registered under, as the identifier of a retained registration is that of the registration that
     * adopts it, wrapped or not by the listeners of either generation. They stay candidates, so that a start that fails,
     * which hands them back, leaves them to the next attempt, until the next stop records them again, or their
     * registration is gone: one collected, which no context adopted, or one created again, is dropped on the way.
     *
     * @param context The context of the generation that starts
     * @return The registrations the context adopted them under, which hold them as its listeners left them
     */
    static List<BeanRegistration<?>> adoptedBy(BeanContext context) {
        List<BeanRegistration<?>> adopted = new ArrayList<>();
        for (Iterator<Candidate> candidates = RETAINED.iterator(); candidates.hasNext(); ) {
            Candidate candidate = candidates.next();
            BeanIdentifier identifier = candidate.identifier().get();
            Class<?> type = candidate.type().get();
            if (identifier == null || type == null) {
                candidates.remove();
                continue;
            }
            for (BeanRegistration<?> registration : context.getActiveBeanRegistrations(type)) {
                if (registration.getIdentifier() == identifier) {
                    adopted.add(registration);
                    break;
                }
            }
        }
        return adopted;
    }

    /**
     * Whether a bean is one this module marks retained: produced with {@link Retain} by a factory of LangChain4j that
     * marks it {@link RetainedByLangChain4j}, as the factories generated for any provider do.
     */
    private static boolean isRetainedByThisModule(BeanDefinition<?> definition) {
        AnnotationMetadata declared = definition.getAnnotationMetadata().getDeclaredMetadata();
        return declared.hasAnnotation(RetainedByLangChain4j.class) && declared.hasStereotype(Retain.class);
    }

    private synchronized ApplicationListeners listeners() {
        ApplicationListeners found = listeners;
        if (found == null) {
            // read as the context stops, which is when the policy is asked, so that a listener added meanwhile counts
            found = new ApplicationListeners(beanContext, isApplicationClass);
            listeners = found;
        }
        return found;
    }

    /**
     * The first bean the bean was made from, itself included, that received what resolves through the stopped
     * context, as its injection points declare it.
     */
    private @Nullable String contextBound(BeanDefinition<?> definition) {
        Set<BeanDefinition<?>> madeFrom = new LinkedHashSet<>();
        madeFrom.add(definition);
        BeanDependencyGraph graph = beanContext instanceof ConfigurableBeanContext configurable ? configurable.findDependencyGraph().orElse(null) : null;
        if (graph != null) {
            madeFrom.addAll(graph.transitiveDependenciesOf(definition));
        }
        for (BeanDefinition<?> candidate : madeFrom) {
            Class<?> bound = receivedContextBound(candidate);
            if (bound != null) {
                return (candidate == definition ? "it receives " : "the bean " + candidate.getBeanType().getName() + " it is made from receives ")
                    + bound.getName() + ", which resolves through the stopped context";
            }
        }
        return null;
    }

    private static @Nullable Class<?> receivedContextBound(BeanDefinition<?> definition) {
        for (Argument<?> argument : definition.getConstructor().getArguments()) {
            if (isContextBound(argument.getType())) {
                return argument.getType();
            }
        }
        for (MethodInjectionPoint<?, ?> method : definition.getInjectedMethods()) {
            for (Argument<?> argument : method.getArguments()) {
                if (isContextBound(argument.getType())) {
                    return argument.getType();
                }
            }
        }
        for (FieldInjectionPoint<?, ?> field : definition.getInjectedFields()) {
            if (isContextBound(field.getType())) {
                return field.getType();
            }
        }
        return null;
    }

    private static boolean isContextBound(Class<?> type) {
        for (Class<?> bound : CONTEXT_BOUND) {
            if (bound.isAssignableFrom(type)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a class was loaded by the class loader of this module, one of its parents, or the platform: the classes
     * of the application are loaded by a child of the loader of the libraries, which a restart replaces.
     */
    private static Predicate<Class<?>> runtimeClassPredicate() {
        Set<ClassLoader> loaders = Collections.newSetFromMap(new IdentityHashMap<>());
        for (ClassLoader loader = LangChain4jRetentionPolicy.class.getClassLoader(); loader != null; loader = loader.getParent()) {
            loaders.add(loader);
        }
        for (ClassLoader loader = ClassLoader.getPlatformClassLoader(); loader != null; loader = loader.getParent()) {
            loaders.add(loader);
        }
        return type -> type.getClassLoader() == null || loaders.contains(type.getClassLoader());
    }

    /**
     * A bean this policy left to the context as it stopped: the bean, by which the context tells whether it retains it,
     * the identifier of its registration, which the context that adopts it registers it under, and the type of its
     * definition, a type of LangChain4j. Each is held weakly, as the queue outlives generations.
     *
     * @param bean The bean
     * @param identifier The identifier of its registration
     * @param type The type of its definition
     */
    private record Candidate(WeakReference<Object> bean, WeakReference<BeanIdentifier> identifier, WeakReference<Class<?>> type) {
    }
}
