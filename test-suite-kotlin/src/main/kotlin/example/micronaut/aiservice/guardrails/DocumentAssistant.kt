package example.micronaut.aiservice.guardrails

import io.micronaut.langchain4j.annotation.AiService

@AiService(tools = [DocumentTools::class])
interface DocumentAssistant {

    fun chat(userMessage: String): String
}
