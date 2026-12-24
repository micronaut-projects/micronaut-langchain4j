package example.micronaut

import dev.langchain4j.data.message.UserMessage
import dev.langchain4j.memory.ChatMemory
import dev.langchain4j.memory.chat.MessageWindowChatMemory
import dev.langchain4j.model.chat.ChatModel
import jakarta.inject.{Provider, Singleton}

import java.util.UUID
import scala.collection.concurrent.TrieMap

@Singleton
class AssistantWithMemory(
  messageWindowChatMemoryBuilder: Provider[MessageWindowChatMemory.Builder],
  model: ChatModel
):

  private val conversations = TrieMap.empty[String, ChatMemory]

  def chat(conversationId: String, message: String): MemoryIdAndResponse =
    val chatMemory = conversations.getOrElse(
      conversationId,
      throw IllegalArgumentException(s"Unknown conversation: $conversationId")
    )
    // One turn at a time, so that concurrent calls do not mix up the messages of a conversation
    chatMemory.synchronized {
      chatMemory.add(UserMessage.from(message))
      val answer = model.chat(chatMemory.messages()).aiMessage()
      chatMemory.add(answer)
      MemoryIdAndResponse(conversationId, answer.text())
    }

  def chat(message: String): MemoryIdAndResponse =
    chat(startConversation(), message)

  private def startConversation(): String =
    val memoryId = UUID.randomUUID().toString
    conversations.putIfAbsent(memoryId, chatMemory(memoryId))
    memoryId

  private def chatMemory(memoryId: String): ChatMemory =
    messageWindowChatMemoryBuilder.get()
      .id(memoryId)
      .build()
