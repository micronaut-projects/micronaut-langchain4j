import { ClientOptions } from "java:com.google.genai.types";
import { BeanCreatedEvent, BeanCreatedEventListener } from "java:io.micronaut.context.event";
import { Singleton } from "java:jakarta.inject";
import { Duration } from "java:java.time";
import { OkHttpClient } from "java:okhttp3";

@Singleton
export class HttpClientCustomizer implements BeanCreatedEventListener<ClientOptions.Builder> { // <1>

    onCreated(event: BeanCreatedEvent<ClientOptions.Builder>): ClientOptions.Builder {
        const httpClient = new OkHttpClient.Builder()
            .callTimeout(Duration.ofMinutes(2))
            .build();
        return event.getBean().customHttpClient(httpClient); // <2>
    }
}
