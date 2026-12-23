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

import io.micronaut.context.annotation.Context;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Requires;
import io.micronaut.context.annotation.Retain;
import jakarta.inject.Named;
import jakarta.inject.Singleton;

import java.util.Map;

/**
 * A model that a factory marks retained as those of LangChain4j are, which receives a map of named customizers, as a
 * client builder may: the tests treat the class of a customizer as a class of the application.
 */
@Factory
@Requires(property = "test.map-model", value = "true")
class MapReceivingModels {

    /**
     * @param customizers The customizers, by name
     * @return The model
     */
    @Context
    @Retain
    @RetainedByLangChain4j
    Customized customized(Map<String, Customizer> customizers) {
        return new Customized(Map.copyOf(customizers));
    }

    /**
     * What customizes the model.
     */
    interface Customizer {
    }

    /**
     * A customizer of the name {@code first}.
     */
    @Singleton
    @Named("first")
    @Requires(property = "test.map-model", value = "true")
    static class First implements Customizer {
    }

    /**
     * The model, made with the customizers it received.
     *
     * @param customizers The customizers, by name
     */
    record Customized(Map<String, Customizer> customizers) {
    }
}
