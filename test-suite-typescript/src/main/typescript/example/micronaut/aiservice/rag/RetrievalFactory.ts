import { TextSegment } from "java:dev.langchain4j.data.segment";
import { EmbeddingModel } from "java:dev.langchain4j.model.embedding";
import { ContentRetriever, EmbeddingStoreContentRetriever } from "java:dev.langchain4j.rag.content.retriever";
import { EmbeddingStore } from "java:dev.langchain4j.store.embedding";
import { Factory, Requires } from "java:io.micronaut.context.annotation";
import { Singleton } from "java:jakarta.inject";

@Requires({ property: "spec.name", value: "RagTest" })
@Factory
export class RetrievalFactory {

    @Singleton // <1>
    contentRetriever(embeddingStore: EmbeddingStore<TextSegment>, embeddingModel: EmbeddingModel): ContentRetriever { // <2>
        return EmbeddingStoreContentRetriever.builder()
            .embeddingStore(embeddingStore)
            .embeddingModel(embeddingModel)
            .maxResults(3)
            .build();
    }
}
