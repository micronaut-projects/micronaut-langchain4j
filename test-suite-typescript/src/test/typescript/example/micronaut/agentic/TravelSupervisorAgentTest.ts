import { AiMessage, SystemMessage, UserMessage } from "java:dev.langchain4j.data.message";
import { ChatModel } from "java:dev.langchain4j.model.chat";
import { ChatRequest } from "java:dev.langchain4j.model.chat.request";
import { ChatResponse } from "java:dev.langchain4j.model.chat.response";
import { Primary, Property, Requires } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Singleton } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { TravelSupervisorAgent } from "./TravelSupervisorAgent";

@Property({ name: "langchain4j.ollama.enabled", value: "false" })
@MicronautTest({ startApplication: false, environments: ["supervisor-test"] })
export class TravelSupervisorAgentTest {

    @Test
    supervisorInvokesTheSubAgents(supervisor: TravelSupervisorAgent): void {
        Assertions.assertEquals("Visit Italy and cook a pizza", supervisor.organize("I love jazz, plan my holidays"));
    }
}

/**
 * Plays the planner of the supervisor: recommends a country, then a recipe, then answers.
 */
@Singleton
@Primary
@Requires({ env: "supervisor-test" })
export class ScriptedPlannerChatModel implements ChatModel.Required {

    doChat(request: ChatRequest): ChatResponse {
        const messages = [...request.messages()];
        const last = messages.at(-1);
        const user = last instanceof UserMessage ? last.singleText() : "";
        const planner = messages
            .some(message => message instanceof SystemMessage && message.text().includes("planner"));
        if (!planner) {
            return this.answer(user.includes("travel expert") ? "Italy" : "Italy - Pizza");
        }
        if (user.includes("'Italy - Pizza'")) {
            return this.invoke("done", { response: "Visit Italy and cook a pizza" });
        }
        if (user.includes("'Italy'")) {
            return this.invoke("suggestRecipe", { country: "Italy" });
        }
        return this.invoke("recommendCountry", { topic: "jazz" });
    }

    private invoke(agentName: string, args: Record<string, string>): ChatResponse {
        return this.answer(JSON.stringify({ agentName, arguments: args }));
    }

    private answer(text: string): ChatResponse {
        return ChatResponse.builder().aiMessage(AiMessage.from(text)).build();
    }
}
