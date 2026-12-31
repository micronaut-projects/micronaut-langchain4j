import { Introspected } from "java:io.micronaut.core.annotation";

@Introspected
export class Musician {

    constructor(readonly name: string, readonly albums: string) {
    }
}
