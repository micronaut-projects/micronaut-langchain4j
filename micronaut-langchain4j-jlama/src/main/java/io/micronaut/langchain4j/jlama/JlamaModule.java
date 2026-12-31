/*
 * Copyright 2017-2024 original authors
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
package io.micronaut.langchain4j.jlama;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.jlama.JlamaChatModel;
import dev.langchain4j.model.jlama.JlamaEmbeddingModel;
import dev.langchain4j.model.jlama.JlamaStreamingChatModel;
import io.micronaut.core.annotation.Internal;
import io.micronaut.langchain4j.annotation.Lang4jConfig;
import io.micronaut.langchain4j.annotation.Lang4jConfig.Model;

/**
 * Generates the configuration binding for Jlama, whose LangChain4j module is deprecated for removal, not before July
 * 2027: use Ollama, or an in-process embedding model, instead.
 */
@Lang4jConfig(
    models = {
        @Model(
            kind = ChatModel.class,
            impl = JlamaChatModel.class)
        ,
        @Model(
            kind = StreamingChatModel.class,
            impl = JlamaStreamingChatModel.class
        ),
        @Model(
            kind = EmbeddingModel.class,
            impl = JlamaEmbeddingModel.class
        )
    }
)
@Internal
final class JlamaModule {
}
