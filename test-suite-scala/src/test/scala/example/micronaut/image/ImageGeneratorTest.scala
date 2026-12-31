package example.micronaut.image

import dev.langchain4j.data.image.Image
import dev.langchain4j.model.output.Response
import org.junit.jupiter.api.Assertions.{assertEquals, assertNull}
import org.junit.jupiter.api.Test

class ImageGeneratorTest:

  @Test
  def keepsTheBase64DataOfTheImage(): Unit =
    val generator = ImageGenerator(prompt =>
      Response.from(Image.builder().base64Data("aW1hZ2U=").mimeType("image/png").build()))

    val image = generator.generate("A cat")

    assertEquals("aW1hZ2U=", image.base64Data())
    assertEquals("image/png", image.mimeType())
    assertNull(image.url())
