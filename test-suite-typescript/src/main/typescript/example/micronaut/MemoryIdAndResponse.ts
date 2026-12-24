import { Introspected } from "java:io.micronaut.core.annotation";

@Introspected
export class MemoryIdAndResponse {

    constructor(readonly memoryId: string, readonly response: string) {
    }
}
