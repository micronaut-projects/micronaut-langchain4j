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

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.EmbeddingStore;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.BeanContext;
import io.micronaut.context.BeanRegistration;
import io.micronaut.context.WatchableBeanContext;
import io.micronaut.context.annotation.Context;
import io.micronaut.context.env.DevelopmentActive;
import io.micronaut.context.reload.ClassChangeEvent;
import io.micronaut.context.reload.ReloadStrategy;
import io.micronaut.context.reload.ResourceKind;
import io.micronaut.context.watch.BeanDefinitionChange;
import io.micronaut.context.watch.BeanDefinitionWatcher;
import io.micronaut.context.watch.ClassChangeWatcher;
import io.micronaut.context.watch.ExecutableMethodChange;
import io.micronaut.context.watch.ExecutableMethodWatcher;
import io.micronaut.context.watch.ResourceChange;
import io.micronaut.context.watch.ResourceWatcher;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.annotation.Order;
import io.micronaut.core.order.Ordered;
import io.micronaut.inject.qualifiers.Qualifiers;
import io.micronaut.langchain4j.annotation.AiService;
import io.micronaut.langchain4j.embedding.InMemoryEmbeddingStoreConfig;
import io.micronaut.langchain4j.interceptor.AiServiceInterceptor;
import io.micronaut.langchain4j.tools.ToolRegistry;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the AI services in step with the application in development mode, without a restart. It exists only in
 * development mode, so nothing of it is on the path of an AI service call.
 *
 * <p>An AI service is built once, on its first call, from the tools, models, chat memory and retrievers of its
 * generation, and kept by the {@link AiServiceInterceptor}; the {@link ToolRegistry} keeps the beans that declare
 * tools. A restart builds them again in the next context, and a change of a method body applied in place runs the
 * new body in the tools already built. What changes in place otherwise is followed here:</p>
 *
 * <ul>
 *     <li>A {@link Tool} method added, removed or replaced, or an {@link AiService} definition added, removed or
 *     replaced, recreates the tool registry and the interceptor: the AI services are built again on their next call,
 *     with the current tools. The beans that received the interceptor, the AI services themselves and the beans that
 *     received them, are created again on top of it.</li>
 *     <li>A class change applied in place that retires a class loader does the same, when there are tools or AI
 *     services: what was built holds instances of the retired classes. The modules that build their own services on
 *     top ({@link DevelopmentServicesRebuild}) rebuild them then, once, whether or not there are any.</li>
 *     <li>A change of the file an in-memory embedding store is read from
 *     ({@code langchain4j.in-memory.embedding-stores.*.path}) recreates that store, and the AI services, which hold the
 *     retrievers built on it.</li>
 * </ul>
 *
 * <p>Once the application has restarted, the methods of the AI services of the retired generations are removed from
 * the set LangChain4j keeps, in a static field, of the AI service methods it validated on a call, which would otherwise
 * keep every retired generation reachable ({@link RetiredAiServiceMethodsEviction}).</p>
 *
 * <p>As the next generation starts, before its other eager beans, a model or a store that a restart retained is
 * created again when a listener of the application, new in this generation, customizes what it is made from: the
 * generation that retained it could not see that listener ({@link LangChain4jRetentionPolicy#recreateCustomizedRetained(WatchableBeanContext, List)}).</p>
 *
 * <p>Prompt templates that an AI service reads from a resource ({@code fromResource}) are read by LangChain4j on each
 * call, so they need nothing here. Each bean is recreated through {@link WatchableBeanContext#recreate(Object)}; a
 * context that does not track bean dependencies recreates nothing. The watches run after those of other modules. This
 * bean holds the context only.</p>
 *
 * @author graemerocher
 * @since 2.5.0
 */
@Internal
@Context
@Order(Ordered.HIGHEST_PRECEDENCE)
@DevelopmentActive
final class DevelopmentAiServicesReloader {

    private static final Logger LOG = LoggerFactory.getLogger(DevelopmentAiServicesReloader.class);
    private static final String CLASSPATH_PREFIX = "classpath:";
    private static final String FILE_PREFIX = "file:";

    private final BeanContext beanContext;
    private volatile boolean anyTools;
    private volatile boolean anyServices;
    /**
     * What each store path resolved to as last seen, the resource the store was read from, a file or an entry of a JAR: a
     * copy of the same path in another root, which the resource lookup shadows, is not.
     */
    private final Map<String, URI> loadedResources = new ConcurrentHashMap<>();

    /**
     * @param beanContext The context, watched when it can be
     */
    DevelopmentAiServicesReloader(BeanContext beanContext) {
        this.beanContext = beanContext;
        if (beanContext instanceof WatchableBeanContext watchable) {
            watchable.methods(Tool.class).watch(new ToolsWatcher());
            watchable.definitions().stereotype(AiService.class).watch(new ServicesWatcher());
            watchable.classChanges().watch(new ClassWatcher());
            watchable.resources(ResourceKind.CONFIG).watch(new StoreFilesWatcher());
            // first of the eager beans, so that none of them, nor a startup listener, receives a model created again here
            List<String> recreated = LangChain4jRetentionPolicy.recreateCustomizedRetained(watchable, LangChain4jRetentionPolicy.adoptedBy(beanContext));
            if (!recreated.isEmpty()) {
                rebuildServices("a listener of the application new in this generation customizes the retained " + recreated);
            }
        }
    }

    /**
     * Builds the AI services again on their next call: the tool registry is recreated from the current tools, and the
     * interceptor, which keeps the services it built, with the beans that received it.
     *
     * @param reason Why, for the log
     */
    private void rebuildServices(String reason) {
        if (!(beanContext instanceof WatchableBeanContext context)) {
            return;
        }
        boolean tools = context.recreate(ToolRegistry.class, null);
        boolean interceptor = context.recreate(AiServiceInterceptor.class, null);
        rebuildOthers(context);
        if (LOG.isDebugEnabled()) {
            LOG.debug("Rebuilding the AI services, since {}: tool registry recreated {}, interceptor recreated {}", reason, tools, interceptor);
        }
    }

    /**
     * Builds again what the modules on top of this one built.
     *
     * @param context The context
     */
    private static void rebuildOthers(WatchableBeanContext context) {
        for (DevelopmentServicesRebuild rebuild : context.getBeansOfType(DevelopmentServicesRebuild.class)) {
            rebuild.rebuild(context);
        }
    }

    private void onStoreFiles(ResourceChange change) {
        if (!(beanContext instanceof WatchableBeanContext context)) {
            return;
        }
        List<String> stores = new ArrayList<>();
        // by path, as several stores may read the same file: what each path resolved to before this change, and now
        Map<String, Optional<URI>> loaded = new HashMap<>();
        Map<String, Optional<URI>> current = new HashMap<>();
        for (BeanRegistration<InMemoryEmbeddingStoreConfig> registration : beanContext.getBeanRegistrations(InMemoryEmbeddingStoreConfig.class)) {
            String path = readFrom(registration.bean());
            if (path == null) {
                continue;
            }
            URI now = current.computeIfAbsent(path, p -> Optional.ofNullable(resolve(p))).orElse(null);
            URI before = loaded.computeIfAbsent(path, p -> Optional.ofNullable(now == null ? loadedResources.get(p) : loadedResources.put(p, now))).orElse(null);
            if (!change.initial() && affects(change, path, before, now)) {
                stores.add(registration.getIdentifier().getName());
            }
        }
        if (stores.isEmpty()) {
            return;
        }
        boolean recreated = false;
        for (String name : stores) {
            if (context.recreate(EmbeddingStore.class, Qualifiers.byName(name))) {
                recreated = true;
                LOG.debug("Recreated the in-memory embedding store {}, since its file changed", name);
            }
        }
        if (recreated) {
            rebuildServices("in-memory embedding stores " + stores + " changed");
        }
    }

    /**
     * The file a store is read from, as {@code InMemoryEmbeddingStoreFactory} chooses it: none when the store is
     * disabled, or read from the inline JSON, which wins over the file.
     *
     * @param config The configuration of the store
     * @return The configured path, or null when the store is not read from a file
     */
    private static @Nullable String readFrom(InMemoryEmbeddingStoreConfig config) {
        return config.enabled() && config.json() == null ? config.path() : null;
    }

    /**
     * The resource a store path resolves to now, as the factory reads it: a file, or an entry of a JAR.
     *
     * @param configuredPath The configured path
     * @return The resource, or null when there is none, or it is not a file nor in one, which a change cannot name
     */
    private @Nullable URI resolve(String configuredPath) {
        if (!(beanContext instanceof ApplicationContext applicationContext)) {
            return null;
        }
        URL url = applicationContext.getEnvironment().getResource(configuredPath).orElse(null);
        if (url == null) {
            return null;
        }
        try {
            URI resource = url.toURI();
            return file(resource) != null ? resource : null;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    /**
     * The file of a resource: the resource itself, or the archive of an entry of a JAR, which a change of the archive
     * replaces.
     */
    private static @Nullable Path file(@Nullable URI resource) {
        if (resource != null && "jar".equals(resource.getScheme())) {
            String archive = resource.getRawSchemeSpecificPart();
            int entry = archive.indexOf("!/");
            try {
                return file(new URI(entry < 0 ? archive : archive.substring(0, entry)));
            } catch (URISyntaxException e) {
                return null;
            }
        }
        if (resource == null || !"file".equals(resource.getScheme())) {
            return null;
        }
        try {
            return Path.of(resource).toAbsolutePath().normalize();
        } catch (IllegalArgumentException | FileSystemNotFoundException e) {
            return null;
        }
    }

    /**
     * Whether a change touched the file of a store. A file path is the changed file itself. A classpath path is the file
     * it was read from, or the one it resolves to now, should a new copy shadow it; a copy of the same path in another
     * root, which the resource lookup shadows, is not, nor is any file when the store was read from a JAR that still
     * wins. When neither is known, any file of that path relative to one of the roots of the change is.
     *
     * @param change The change
     * @param configuredPath The configured path of the store
     * @param loaded The resource the store was read from, when known
     * @param current The resource the path resolves to now, when known
     * @return Whether the store is read again
     */
    static boolean affects(ResourceChange change, String configuredPath, @Nullable URI loaded, @Nullable URI current) {
        if (configuredPath.startsWith(FILE_PREFIX)) {
            String file = configuredPath.substring(FILE_PREFIX.length());
            return !file.isEmpty() && touches(change, Path.of(file).toAbsolutePath().normalize());
        }
        Path relative = classpathResource(configuredPath);
        if (relative == null) {
            return false;
        }
        if (loaded == null && current == null) {
            return isResource(change.roots(), change.changed(), relative) || isResource(change.roots(), change.removed(), relative);
        }
        Path currentFile = file(current);
        boolean touched = currentFile != null && isFile(change.changed(), currentFile);
        if (loaded != null) {
            Path loadedFile = file(loaded);
            return touched || loadedFile != null && touches(change, loadedFile);
        }
        // the file it was read from is not known: a copy removed may have been it
        return touched || isResource(change.roots(), change.removed(), relative);
    }

    /**
     * Whether a change changed or removed a file.
     */
    private static boolean touches(ResourceChange change, Path file) {
        return isFile(change.changed(), file) || isFile(change.removed(), file);
    }

    /**
     * The resource a classpath path names, relative to the resource roots, with or without its prefix.
     *
     * @param configuredPath The configured path
     * @return The relative path, or null when it names no resource
     */
    private static @Nullable Path classpathResource(String configuredPath) {
        String resource = configuredPath.startsWith(CLASSPATH_PREFIX) ? configuredPath.substring(CLASSPATH_PREFIX.length()) : configuredPath;
        while (resource.startsWith("/")) {
            resource = resource.substring(1);
        }
        return resource.isEmpty() ? null : Path.of(resource).normalize();
    }

    private static boolean isFile(List<Path> paths, Path file) {
        for (Path changed : paths) {
            if (changed.toAbsolutePath().normalize().equals(file)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isResource(List<Path> roots, List<Path> paths, Path resource) {
        for (Path changed : paths) {
            Path absolute = changed.toAbsolutePath().normalize();
            for (Path root : roots) {
                Path base = root.toAbsolutePath().normalize();
                if (absolute.startsWith(base) && base.relativize(absolute).equals(resource)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean changed(@Nullable List<?> added, @Nullable List<?> removed) {
        return added != null && !added.isEmpty() || removed != null && !removed.isEmpty();
    }

    /**
     * The AI service methods LangChain4j validated on a call, which it keeps in a static set of
     * {@code AiServiceValidation}: the methods of a retired generation are removed from it.
     *
     * <p>LangChain4j offers no API for this. {@code dev.langchain4j.service.AiServiceValidation.VALID_METHODS} (1.22.0)
     * is a private static {@code HashSet<Method>}, which every AI service call adds its method to and nothing ever
     * clears, so it keeps the AI service interfaces of every retired generation, and their class loaders, reachable.
     * This is reported upstream as langchain4j/langchain4j#6867; a later LangChain4j makes the set concurrent, which
     * still keeps every generation reachable. The field is read once, reflectively; should it be missing or of another
     * type, nothing is evicted, which is logged once at debug level, and {@code ValidatedMethodsTest} fails, so that this
     * can be revisited.</p>
     */
    static final class ValidatedMethods {
        static final String VALIDATION = "dev.langchain4j.service.AiServiceValidation";
        static final String FIELD = "VALID_METHODS";
        private static final @Nullable Set<Method> METHODS = find(VALIDATION, FIELD);

        private ValidatedMethods() {
        }

        /**
         * The methods LangChain4j validated.
         *
         * @return The set LangChain4j keeps, or null when it was not found
         */
        static @Nullable Set<Method> methods() {
            return METHODS;
        }

        /**
         * Reads a static set of methods of LangChain4j.
         *
         * @param className The class that declares it
         * @param fieldName The field
         * @return The set, or null when the class, the field or access to it is missing
         */
        @SuppressWarnings("unchecked")
        static @Nullable Set<Method> find(String className, String fieldName) {
            try {
                Field field = Class.forName(className, false, AiServices.class.getClassLoader()).getDeclaredField(fieldName);
                if (Modifier.isStatic(field.getModifiers()) && Set.class.isAssignableFrom(field.getType()) && field.trySetAccessible()) {
                    return (Set<Method>) field.get(null);
                }
                LOG.debug("The AI service methods LangChain4j validated, {}.{}, cannot be read: the methods of a retired generation are not removed from them", className, fieldName);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                LOG.debug("The AI service methods LangChain4j validated, {}.{}, cannot be read: the methods of a retired generation are not removed from them", className, fieldName, e);
            }
            return null;
        }

        /**
         * Removes the methods of every loader that is not of the runtime classpath, the generations retired in place
         * included. Called only by {@link RetiredAiServiceMethodsEviction} as the context of the next generation is
         * configured, when nothing calls an AI service: the generation the restart stopped has served what it drained
         * and stopped its executors, and the next one has not started. A loader retired in place, while the
         * application serves, is left until the next restart.
         */
        static void evictRetired() {
            Set<Method> methods = METHODS;
            if (methods == null) {
                return;
            }
            try {
                methods.removeIf(method -> !isRuntime(method.getDeclaringClass()));
            } catch (ConcurrentModificationException e) {
                // a caller the restart does not stop, such as another context of the process: the methods are left until
                // the next restart, rather than failing the start of this generation
                LOG.debug("Could not remove the retired AI service methods LangChain4j validated, since a call added to them meanwhile", e);
            }
        }

        private static boolean isRuntime(Class<?> type) {
            ClassLoader loader = type.getClassLoader();
            for (ClassLoader runtime = ValidatedMethods.class.getClassLoader(); runtime != null; runtime = runtime.getParent()) {
                if (runtime == loader) {
                    return true;
                }
            }
            return loader == null || loader == ClassLoader.getPlatformClassLoader();
        }
    }

    /**
     * Follows the tool methods. The first batch only says whether there are any.
     */
    private final class ToolsWatcher implements ExecutableMethodWatcher<Tool>, Ordered {
        @Override
        public void onChange(ExecutableMethodChange<Tool> change) {
            anyTools = !change.current().isEmpty();
            if (!change.initial() && changed(change.added(), change.removed())) {
                rebuildServices("tool methods changed: " + change);
            }
        }

        @Override
        public int getOrder() {
            return Ordered.LOWEST_PRECEDENCE;
        }
    }

    /**
     * Follows the AI service definitions. The first batch only says whether there are any.
     */
    private final class ServicesWatcher implements BeanDefinitionWatcher<Object>, Ordered {
        @Override
        public void onChange(BeanDefinitionChange<Object> change) {
            anyServices = !change.current().isEmpty();
            if (!change.initial() && changed(change.added(), change.removed())) {
                rebuildServices("AI service definitions changed: " + change);
            }
        }

        @Override
        public int getOrder() {
            return Ordered.LOWEST_PRECEDENCE;
        }
    }

    /**
     * Follows a class change applied in place that retires a class loader.
     */
    private final class ClassWatcher implements ClassChangeWatcher, Ordered {
        @Override
        public void onChange(ClassChangeEvent change) {
            if (change.strategy() == ReloadStrategy.RESTART) {
                // the methods are removed once this generation has stopped, as the next one is configured
                RetiredAiServiceMethodsEviction.restarting(change.newLoader());
            }
            if (change.strategy() == ReloadStrategy.RESTART || change.retiredLoaders().isEmpty()) {
                // a restart builds everything again; a method body changed in place runs in the tools already built
                return;
            }
            if (anyTools || anyServices) {
                rebuildServices("a reload retired a class loader");
            } else if (beanContext instanceof WatchableBeanContext context) {
                // the services the modules on top build hold the retired classes too: they are rebuilt here only, once
                rebuildOthers(context);
            }
        }

        @Override
        public int getOrder() {
            return Ordered.LOWEST_PRECEDENCE;
        }
    }

    /**
     * Follows the files of the configuration root, among which the in-memory embedding stores are read from.
     */
    private final class StoreFilesWatcher implements ResourceWatcher, Ordered {
        @Override
        public void onChange(ResourceChange change) {
            onStoreFiles(change);
        }

        @Override
        public int getOrder() {
            return Ordered.LOWEST_PRECEDENCE;
        }
    }
}
