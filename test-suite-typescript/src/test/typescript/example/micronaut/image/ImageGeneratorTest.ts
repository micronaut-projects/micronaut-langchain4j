import { Image } from "java:dev.langchain4j.data.image";
import { ImageModel } from "java:dev.langchain4j.model.image";
import { Response } from "java:dev.langchain4j.model.output";
import { Property, Requires } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Singleton } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { ImageGenerator } from "./ImageGenerator";

@Property({ name: "spec.name", value: "ImageGeneratorTest" })
@Property({ name: "langchain4j.ollama.enabled", value: "false" })
@MicronautTest({ startApplication: false })
export class ImageGeneratorTest {

    @Test
    keepsTheBase64DataOfTheImage(generator: ImageGenerator): void {
        const image = generator.generate("A cat");

        Assertions.assertEquals("aW1hZ2U=", image.base64Data());
        Assertions.assertEquals("image/png", image.mimeType());
        Assertions.assertNull(image.url());
    }
}

@Singleton
@Requires({ property: "spec.name", value: "ImageGeneratorTest" })
export class FixedImageModel implements ImageModel.Required {

    generate(prompt: string): Response<Image> {
        return Response.from(Image.builder().base64Data("aW1hZ2U=").mimeType("image/png").build());
    }
}
