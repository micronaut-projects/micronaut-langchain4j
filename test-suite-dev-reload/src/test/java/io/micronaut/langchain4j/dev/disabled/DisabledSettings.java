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
package io.micronaut.langchain4j.dev.disabled;

import io.micronaut.context.annotation.EachProperty;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * Settings of a kind, through a stereotype the class does not retain at runtime, in a disabled bean configuration.
 */
@DisabledSettings.EachDisabled
public final class DisabledSettings {

    /**
     * A stereotype of {@code @EachProperty} the class it annotates does not retain at runtime.
     */
    @EachProperty("test.disabled-settings")
    @Retention(RetentionPolicy.CLASS)
    @interface EachDisabled {
    }
}
