import { Image } from "java:dev.langchain4j.data.image";
import { ImageModel } from "java:dev.langchain4j.model.image";
import { Singleton } from "java:jakarta.inject";

@Singleton
export class ImageGenerator {

    constructor(private readonly imageModel: ImageModel) { // <1>
    }

    generate(prompt: string): Image {
        return this.imageModel.generate(prompt).content(); // <2>
    }
}
