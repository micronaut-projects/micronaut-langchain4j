import { Introspected } from "java:io.micronaut.core.annotation";
import { JsonSchema } from "java:io.micronaut.jsonschema";
import type { int } from "micronaut";

/**
 * A conference talk recommended to an attendee.
 */
@JsonSchema // <1>
@Introspected
export class TalkRecommendation {

    /**
     * @param title The title of the talk
     * @param reason Why the talk matches the interests of the attendee
     * @param score How well the talk matches the interests, from 1 to 5
     */
    constructor(readonly title: string,
                readonly reason: string,
                readonly score: int) {
    }
}
