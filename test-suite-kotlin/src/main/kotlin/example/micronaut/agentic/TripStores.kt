package example.micronaut.agentic

import dev.langchain4j.agentic.scope.AgenticScopeStore
import dev.langchain4j.agentic.scope.InMemoryAgenticScopeStore
import io.micronaut.context.annotation.Factory
import jakarta.inject.Named
import jakarta.inject.Singleton

@Factory
internal class TripStores {

    @Singleton
    @Named("trip-planner") // <1>
    fun store(): AgenticScopeStore = InMemoryAgenticScopeStore() // <2>
}
