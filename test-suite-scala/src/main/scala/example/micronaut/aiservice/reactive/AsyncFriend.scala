package example.micronaut.aiservice.reactive

import dev.langchain4j.service.SystemMessage
import io.micronaut.langchain4j.annotation.AiService
import org.reactivestreams.Publisher

import java.util.concurrent.CompletableFuture

@AiService
trait AsyncFriend:

  @SystemMessage(Array("You are a good friend of mine. Answer using slang."))
  def chat(userMessage: String): CompletableFuture[String] // <1>

  @SystemMessage(Array("You are a good friend of mine. Answer using slang."))
  def stream(userMessage: String): Publisher[String] // <2>
