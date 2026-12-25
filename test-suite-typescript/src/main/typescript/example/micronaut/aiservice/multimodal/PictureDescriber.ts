import { SystemMessage, UserMessage, V } from "java:dev.langchain4j.service";
import { AiService, ImageUrl, PdfUrl } from "java:io.micronaut.langchain4j.annotation";
import { URI } from "java:java.net";
import { provided } from "micronaut";

@AiService
export abstract class PictureDescriber {

    @SystemMessage("You describe pictures for visually impaired people")
    describe(@UserMessage question: string,
             @UserMessage @ImageUrl picture: string): string { // <1>
        return provided();
    }

    @UserMessage("Summarize the {{topic}} of this document")
    summarize(@V("topic") topic: string,
              @UserMessage @PdfUrl document: URI): string { // <2>
        return provided();
    }
}
