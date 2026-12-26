package example.micronaut.aiservice.rag

import dev.langchain4j.data.segment.TextSegment
import dev.langchain4j.model.embedding.EmbeddingModel
import dev.langchain4j.rag.content.retriever.{ContentRetriever, EmbeddingStoreContentRetriever}
import dev.langchain4j.store.embedding.EmbeddingStore
import io.micronaut.context.annotation.{Factory, Requires}
import jakarta.inject.Singleton

@Requires(property = "spec.name", value = "RagTest")
@Factory
class RetrievalFactory:

  @Singleton // <1>
  def contentRetriever(embeddingStore: EmbeddingStore[TextSegment], embeddingModel: EmbeddingModel): ContentRetriever = // <2>
    EmbeddingStoreContentRetriever.builder()
      .embeddingStore(embeddingStore)
      .embeddingModel(embeddingModel)
      .maxResults(3)
      .build()
