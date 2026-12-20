/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.langchain4j.dev;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import io.micronaut.context.annotation.Requires;
import io.micronaut.context.event.BeanCreatedEvent;
import io.micronaut.context.event.BeanCreatedEventListener;
import jakarta.inject.Singleton;

/**
 * Wraps the chat models, as a library on the classpath may: the restart does not replace it, so the model it wraps is
 * retained, and the next generation applies it again to the model it adopts.
 */
@Singleton
@Requires(property = "test.library-decorator", value = "true")
public class LibraryModelDecorator implements BeanCreatedEventListener<ChatModel> {
    @Override
    public ChatModel onCreated(BeanCreatedEvent<ChatModel> event) {
        return new Decorated(event.getBean());
    }

    /**
     * A chat model the library wrapped.
     *
     * @param delegate The model it wraps
     */
    public record Decorated(ChatModel delegate) implements ChatModel {
        @Override
        public ChatResponse chat(ChatRequest request) {
            return delegate.chat(request);
        }
    }
}
