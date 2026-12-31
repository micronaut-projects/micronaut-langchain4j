import { ChatMessage, SystemMessage, UserMessage } from "java:dev.langchain4j.data.message";
import { ChatModel } from "java:dev.langchain4j.model.chat";
import { Singleton } from "java:jakarta.inject";
import { Musician } from "./Musician";

@Singleton
export class MusicianAssistant {

    private static readonly SYSTEM_MSG = SystemMessage.from(`
        You are an expert in Jazz music.
        Reply with only the names of the artists, albums, etc.
        Be very concise.
        If a list is given, separate the items with commas.`);

    constructor(private readonly model: ChatModel) { // <1>
    }

    generateTopThreeAlbums(name: string): Musician {
        const messages = MusicianAssistant.generateTopThreeAlbumsMessages(name);
        const albums = this.model.chat(messages);
        const topThreeAlbums = albums.aiMessage().text();
        return new Musician(name, topThreeAlbums);
    }

    private static generateTopThreeAlbumsMessages(name: string): ChatMessage[] {
        return [
            MusicianAssistant.SYSTEM_MSG,
            UserMessage.from(`Only list the top 3 albums of ${name}`)
        ];
    }
}
