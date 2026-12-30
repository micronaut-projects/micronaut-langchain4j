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
package io.micronaut.langchain4j.utils;

import io.micronaut.context.BeanContext;
import io.micronaut.core.annotation.Internal;

import java.lang.reflect.Constructor;
import java.util.Optional;

/**
 * Resolves the guardrail classes declared by annotations.
 *
 * @since 2.5.0
 */
@Internal
public final class GuardrailUtils {

    private GuardrailUtils() {
    }

    /**
     * Resolves a guardrail class as a bean, otherwise instantiates it with its no-argument constructor.
     *
     * @param beanContext    The bean context
     * @param guardrailClass The guardrail class
     * @param <G>            The type of the guardrail
     * @return The guardrail
     */
    public static <G> G resolve(BeanContext beanContext, Class<? extends G> guardrailClass) {
        Optional<? extends G> bean = beanContext.findBean(guardrailClass);
        if (bean.isPresent()) {
            return bean.get();
        }
        try {
            Constructor<? extends G> constructor = guardrailClass.getDeclaredConstructor();
            constructor.trySetAccessible();
            return constructor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                "No Micronaut bean of type [" + guardrailClass.getName() + "] found. " +
                "Register the guardrail class as a Micronaut bean (e.g. annotate it with @Singleton).", e);
        }
    }
}
