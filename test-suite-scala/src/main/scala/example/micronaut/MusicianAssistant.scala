package example.micronaut

import dev.langchain4j.data.message.{ChatMessage, SystemMessage, UserMessage}
import dev.langchain4j.model.chat.ChatModel
import jakarta.inject.Singleton

import scala.jdk.CollectionConverters.*

@Singleton
class MusicianAssistant(model: ChatModel): // <1>

  def generateTopThreeAlbums(name: String): Musician =
    val albums = model.chat(topThreeAlbumsMessages(name).asJava)
    Musician(name, albums.aiMessage().text())

  private def topThreeAlbumsMessages(name: String): List[ChatMessage] =
    List(
      MusicianAssistant.SystemMsg,
      UserMessage.from(s"Only list the top 3 albums of $name")
    )

object MusicianAssistant:
  private val SystemMsg = SystemMessage.from(
    """You are an expert in Jazz music.
      |Reply with only the names of the artists, albums, etc.
      |Be very concise.
      |If a list is given, separate the items with commas.""".stripMargin)
