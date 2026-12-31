import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";
import { LegalDocumentTools } from "./LegalDocumentTools";

@AiService({ tools: [LegalDocumentTools] })
export abstract class CompanyBot {

    ask(question: string): string {
        return provided();
    }
}
