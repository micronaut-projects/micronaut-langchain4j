from dev.langchain4j.agentic.scope import AgenticScopeStore, InMemoryAgenticScopeStore
from jakarta.inject import Named, Singleton
from micronaut.context.annotation import Factory


@Factory
class TripStores:

    @Singleton
    @Named("trip-planner")  # <1>
    def store(self) -> AgenticScopeStore:
        return InMemoryAgenticScopeStore()  # <2>
