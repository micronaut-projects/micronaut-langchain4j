import { Embedding } from "java:dev.langchain4j.data.embedding";
import { TextSegment } from "java:dev.langchain4j.data.segment";
import { EmbeddingModel } from "java:dev.langchain4j.model.embedding";
import { Response } from "java:dev.langchain4j.model.output";
import { Primary, Requires } from "java:io.micronaut.context.annotation";
import { Singleton } from "java:jakarta.inject";
import { ArrayList, List } from "java:java.util";

/**
 * Embedding model of the `scripted-test` environment: every text has the same embedding.
 */
@Singleton
@Primary
@Requires({ env: "scripted-test" })
export class ScriptedEmbeddingModel implements EmbeddingModel.Required {

    embedAll(segments: List<TextSegment>): Response<List<Embedding>> {
        const embeddings = new ArrayList<Embedding>();
        for (const segment of segments) {
            embeddings.add(new Embedding([1, 0]));
        }
        return Response.from(embeddings);
    }
}
