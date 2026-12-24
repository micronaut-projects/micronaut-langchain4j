import { Tool } from "java:dev.langchain4j.agent.tool";
import { Singleton } from "java:jakarta.inject";
import { LocalDate } from "java:java.time";

@Singleton // <1>
export class LegalDocumentTools {

    @Tool("Returns the last time the PRIVACY document was updated") // <2>
    lastUpdatePrivacy(): LocalDate {
        return LocalDate.of(2013, 3, 9); // <3>
    }
}
