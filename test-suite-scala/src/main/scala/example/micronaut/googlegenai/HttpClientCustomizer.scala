package example.micronaut.googlegenai

import com.google.genai.types.ClientOptions
import io.micronaut.context.event.{BeanCreatedEvent, BeanCreatedEventListener}
import jakarta.inject.Singleton
import okhttp3.OkHttpClient

import java.time.Duration

@Singleton
class HttpClientCustomizer extends BeanCreatedEventListener[ClientOptions.Builder]: // <1>

  override def onCreated(event: BeanCreatedEvent[ClientOptions.Builder]): ClientOptions.Builder =
    val httpClient = OkHttpClient.Builder()
      .callTimeout(Duration.ofMinutes(2))
      .build()
    event.getBean.customHttpClient(httpClient) // <2>
