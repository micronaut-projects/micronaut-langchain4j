import { JsonArraySchema, JsonObjectSchema, JsonSchema } from "java:dev.langchain4j.model.chat.request.json";
import { StructuredOutputSchemaProvider } from "java:io.micronaut.langchain4j.jsonschema";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { TalkRecommendation } from "../../../structured/TalkRecommendation";
import { StructuredOutputChatModel } from "./StructuredOutputChatModel";
import { TalkAdvisor } from "./TalkAdvisor";

@MicronautTest({ startApplication: false, environments: ["structured-output"] })
export class StructuredOutputTest {

    @Inject
    private talkAdvisor!: TalkAdvisor;

    @Inject
    private chatModel!: StructuredOutputChatModel;

    @Inject
    private schemaProvider!: StructuredOutputSchemaProvider;

    @Test
    sendsTheGeneratedSchema(): void {
        const recommendation = this.talkAdvisor.recommend("LLMs and Java"); // <1>
        Assertions.assertEquals("Structured outputs", recommendation.title);
        Assertions.assertEquals("You like LLMs", recommendation.reason);
        Assertions.assertTrue(recommendation.score === 5);

        const schema = this.sentSchema(); // <2>
        Assertions.assertEquals("TalkRecommendation", schema.name());
        const root = schema.rootElement();
        Assertions.assertEquals(this.schemaProvider.findSchema(TalkRecommendation).orElseThrow(), root); // <3>

        if (!(root instanceof JsonObjectSchema)) {
            throw new Error("the schema of an object is expected");
        }
        Assertions.assertEquals("A conference talk recommended to an attendee.", root.description());
        Assertions.assertEquals("reason,score,title", [...root.properties().keySet()].sort().join(","));
        Assertions.assertEquals("Why the talk matches the interests of the attendee", root.properties().get("reason")?.description());
    }

    @Test
    sendsTheGeneratedSchemaOfListElements(): void {
        const shortlist = this.talkAdvisor.shortlist("LLMs and Java");
        Assertions.assertTrue(shortlist.length === 1);

        const schema = this.sentSchema();
        Assertions.assertEquals("List_of_TalkRecommendation", schema.name());
        const root = schema.rootElement();
        const values = root instanceof JsonObjectSchema ? root.properties().get("values") : null;
        if (!(values instanceof JsonArraySchema)) {
            throw new Error("the schema of an array is expected");
        }
        Assertions.assertEquals(this.schemaProvider.findSchema(TalkRecommendation).orElseThrow(), values.items());
    }

    private sentSchema(): JsonSchema {
        const request = this.chatModel.lastRequest;
        if (request === null) {
            throw new Error("the model received no request");
        }
        return request.responseFormat().jsonSchema();
    }
}
