package example.micronaut.aiservice.tools

import io.micronaut.langchain4j.annotation.AiService

@AiService(tools = Array(classOf[LegalDocumentTools]))
trait CompanyBot:

  def ask(question: String): String
