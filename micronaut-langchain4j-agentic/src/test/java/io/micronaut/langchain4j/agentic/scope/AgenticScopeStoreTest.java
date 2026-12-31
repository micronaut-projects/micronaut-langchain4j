package io.micronaut.langchain4j.agentic.scope;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.declarative.AgenticScopeStoreSupplier;
import dev.langchain4j.agentic.declarative.SequenceAgent;
import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.agentic.scope.AgenticScopeAccess;
import dev.langchain4j.agentic.scope.AgenticScopeCheckpoint;
import dev.langchain4j.agentic.scope.AgenticScopeStore;
import dev.langchain4j.agentic.scope.InMemoryAgenticScopeStore;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.V;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Primary;
import io.micronaut.context.annotation.Requires;
import io.micronaut.langchain4j.agentic.annotation.AgenticService;
import io.micronaut.inject.qualifiers.Qualifiers;
import jakarta.inject.Named;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The scopes of an agentic service are persisted in the {@link AgenticScopeStore} bean.
 */
class AgenticScopeStoreTest {

    private static final String SPEC_NAME = "AgenticScopeStoreTest";

    @Test
    void theScopesArePersistedInTheStoreBean() {
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "stores", "default"))) {
            assertEquals("draft of cats, reviewed", context.getBean(Publisher.class).publish("1", "cats"));
            assertEquals(1, context.getBean(AgenticScopeStore.class).getAllKeys().size());
        }
    }

    @Test
    void aCheckpointCanBeForkedAndRolledBackTo() {
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "stores", "default"))) {
            Publisher publisher = context.getBean(Publisher.class);
            publisher.publish("1", "cats");
            AgenticScope scope = publisher.getAgenticScope("1");
            AgenticScopeCheckpoint afterDraft = scope.checkpoints().stream()
                .filter(checkpoint -> "draft".equals(checkpoint.agentName()))
                .findFirst().orElseThrow();
            AgenticScope fork = scope.fork(afterDraft.id(), "2");
            assertEquals("draft of cats", fork.readState("text"));
            assertEquals("draft of cats, reviewed", scope.readState("text"));
            scope.rollback(afterDraft.id());
            assertEquals("draft of cats", scope.readState("text"));
        }
    }

    @Test
    void theStoreNamedLikeTheServicePrecedesTheDefaultOne() {
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "stores", "named"))) {
            context.getBean(Publisher.class).publish("1", "cats");
            assertEquals(1, context.getBean(AgenticScopeStore.class, Qualifiers.byName("publisher")).getAllKeys().size());
            assertTrue(context.getBean(AgenticScopeStore.class).getAllKeys().isEmpty());
        }
    }

    @Test
    void theSupplierOfTheAgentPrecedesTheBean() {
        SupplyingPublisher.STORE.getAllKeys().forEach(SupplyingPublisher.STORE::delete);
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "stores", "default"))) {
            context.getBean(SupplyingPublisher.class).publish("1", "cats");
            assertFalse(SupplyingPublisher.STORE.getAllKeys().isEmpty());
            assertTrue(context.getBean(AgenticScopeStore.class).getAllKeys().isEmpty());
        }
    }

    @Test
    void theSupplierOfAParentInterfacePrecedesTheBean() {
        StoreSupplier.STORE.getAllKeys().forEach(StoreSupplier.STORE::delete);
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME, "stores", "default"))) {
            context.getBean(InheritingPublisher.class).publish("1", "cats");
            assertFalse(StoreSupplier.STORE.getAllKeys().isEmpty());
            assertTrue(context.getBean(AgenticScopeStore.class).getAllKeys().isEmpty());
        }
    }

    @Test
    void theStoreIsOptional() {
        try (var context = ApplicationContext.run(Map.of("spec.name", SPEC_NAME))) {
            Publisher publisher = context.getBean(Publisher.class);
            publisher.publish("1", "cats");
            assertEquals(List.of(), publisher.getAgenticScope("1").checkpoints());
        }
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AgenticService(named = "publisher")
    public interface Publisher extends AgenticScopeAccess {
        @SequenceAgent(outputKey = "text", subAgents = {Drafter.class, Reviewer.class})
        String publish(@MemoryId String id, @V("topic") String topic);
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AgenticService
    public interface SupplyingPublisher {
        AgenticScopeStore STORE = new InMemoryAgenticScopeStore();

        @SequenceAgent(outputKey = "text", subAgents = {Drafter.class, Reviewer.class})
        String publish(@MemoryId String id, @V("topic") String topic);

        @AgenticScopeStoreSupplier
        static AgenticScopeStore store() {
            return STORE;
        }
    }

    public interface StoreSupplier {
        AgenticScopeStore STORE = new InMemoryAgenticScopeStore();

        @AgenticScopeStoreSupplier
        static AgenticScopeStore store() {
            return STORE;
        }
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AgenticService
    public interface InheritingPublisher extends StoreSupplier {
        @SequenceAgent(outputKey = "text", subAgents = {Drafter.class, Reviewer.class})
        String publish(@MemoryId String id, @V("topic") String topic);
    }

    public static class Drafter {
        @Agent(description = "Writes a draft", outputKey = "text")
        public static String draft(@V("topic") String topic) {
            return "draft of " + topic;
        }
    }

    public static class Reviewer {
        @Agent(description = "Reviews a text", outputKey = "text")
        public static String review(@V("text") String text) {
            return text + ", reviewed";
        }
    }

    @Factory
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class Stores {
        @Singleton
        @Primary
        @Requires(property = "stores")
        AgenticScopeStore defaultStore() {
            return new InMemoryAgenticScopeStore();
        }

        @Singleton
        @Named("publisher")
        @Requires(property = "stores", value = "named")
        AgenticScopeStore publisherStore() {
            return new InMemoryAgenticScopeStore();
        }
    }
}
