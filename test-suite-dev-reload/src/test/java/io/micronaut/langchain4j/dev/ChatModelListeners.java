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

import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelRequestContext;
import io.micronaut.context.annotation.Requires;
import jakarta.inject.Named;
import jakarta.inject.Singleton;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Chat model listeners, which the configuration of every model receives, whatever its name: one named as a model is,
 * and one of no name, which the tests treat as a class of the application.
 */
final class ChatModelListeners {

    private ChatModelListeners() {
    }

    /**
     * A listener named as the model {@code other} is, which counts the requests it sees.
     */
    @Singleton
    @Named("other")
    @Requires(property = "test.chat-model-listeners", value = "true")
    static class OfTheName implements ChatModelListener {
        static final AtomicInteger REQUESTS = new AtomicInteger();

        @Override
        public void onRequest(ChatModelRequestContext requestContext) {
            REQUESTS.incrementAndGet();
        }
    }

    /**
     * A listener of no name.
     */
    @Singleton
    @Requires(property = "test.chat-model-listeners", value = "true")
    static class OfNoName implements ChatModelListener {
    }
}
