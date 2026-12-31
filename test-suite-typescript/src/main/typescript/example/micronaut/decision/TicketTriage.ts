import { V } from "java:dev.langchain4j.service";
import { Choice, Decide } from "java:dev.langchain4j.service.decision";
import { DecisionService } from "java:io.micronaut.langchain4j.annotation";
import { provided } from "micronaut";
import { Team } from "./Team";

@DecisionService // <1>
export abstract class TicketTriage {

    @Decide("Is this message spam?")
    isSpam(@V("message") message: string): boolean { // <2>
        return provided();
    }

    @Decide("Which team should handle this ticket?")
    route(@V("ticket") ticket: string): Team { // <3>
        return provided();
    }

    @Decide("Which team should handle this ticket?")
    routeWithProbabilities(@V("ticket") ticket: string): Choice<Team> { // <4>
        return provided();
    }
}
