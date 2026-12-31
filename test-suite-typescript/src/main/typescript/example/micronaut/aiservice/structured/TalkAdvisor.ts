import { SystemMessage } from "java:dev.langchain4j.service";
import { AiService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";
import { TalkRecommendation } from "../../../structured/TalkRecommendation";

@AiService
export abstract class TalkAdvisor {

    @SystemMessage("You recommend conference talks to attendees.")
    recommend(interests: string): TalkRecommendation { // <1>
        return provided();
    }

    @SystemMessage("You recommend conference talks to attendees.")
    shortlist(interests: string): TalkRecommendation[] { // <2>
        return provided();
    }
}
