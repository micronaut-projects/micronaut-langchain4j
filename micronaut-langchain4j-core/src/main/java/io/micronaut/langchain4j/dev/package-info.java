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
/**
 * Development mode support: what survives a restart of the application, and what is rebuilt when its classes or
 * resources change. Nothing here is loaded outside development mode, but for the marker the generated model factories
 * carry and a context configurer that reads a flag as a context starts.
 */
@NullMarked
package io.micronaut.langchain4j.dev;

import org.jspecify.annotations.NullMarked;
