import { TextSegment } from "java:dev.langchain4j.data.segment";
import { EmbeddingModel } from "java:dev.langchain4j.model.embedding";
import { EmbeddingStore } from "java:dev.langchain4j.store.embedding";
import { Property } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { Expert } from "./Expert";

@Property({ name: "spec.name", value: "RagTest" })
@MicronautTest({ startApplication: false, environments: ["scripted-test"] })
export class RagTest {

    @Test
    retrievedContentIsPassedToTheModel(expert: Expert, embeddingStore: EmbeddingStore<TextSegment>, embeddingModel: EmbeddingModel): void {
        const fact = TextSegment.from("Micronaut LangChain4j integrates LangChain4j with the Micronaut framework.");
        embeddingStore.add(embeddingModel.embed(fact).content(), fact); // <1>

        const result = expert.ask("What does Micronaut LangChain4j do?"); // <2>

        Assertions.assertNotNull(result.content());
        Assertions.assertTrue([...result.sources()].some(content => content.textSegment().text() === fact.text())); // <3>
    }
}
