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

import io.micronaut.context.BeanContext;
import io.micronaut.context.BeanRegistration;
import io.micronaut.context.event.BeanCreatedEvent;
import io.micronaut.context.event.BeanCreatedEventListener;
import io.micronaut.context.env.DevelopmentActive;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.annotation.Order;
import io.micronaut.core.order.Ordered;
import io.micronaut.inject.BeanDefinition;
import jakarta.inject.Singleton;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Claims, for this context, the models and stores the previous generation retained that {@link LangChain4jRetentionPolicy}
 * left to it, as the context adopts them: the context applies its bean created listeners to each instance it adopted
 * before its eager beans start, and this one comes first, so it receives the instance as it was retained, before any
 * listener of this generation wraps it. Another context of the process, which adopts beans of its own, does not claim
 * these.
 *
 * <p>An instance it receives is compared with the few the previous generation retained, if any: none once they are
 * claimed. A listener of the application of the same, highest, precedence may run first, their order being unspecified:
 * should it wrap a model, that model is left as it was adopted.</p>
 */
@Internal
@Singleton
@Order(Ordered.HIGHEST_PRECEDENCE)
@DevelopmentActive
final class RetainedAdoptions implements BeanCreatedEventListener<Object> {

    private final BeanContext beanContext;
    private final Queue<Adopted> adopted = new ConcurrentLinkedQueue<>();

    /**
     * @param beanContext The context, whose registrations hold the beans it claimed as its listeners left them
     */
    RetainedAdoptions(BeanContext beanContext) {
        this.beanContext = beanContext;
    }

    @Override
    public Object onCreated(BeanCreatedEvent<Object> event) {
        Object bean = event.getBean();
        if (LangChain4jRetentionPolicy.claim(bean)) {
            adopted.add(new Adopted(event.getBeanDefinition(), event.getBeanIdentifier().getName()));
        }
        return bean;
    }

    /**
     * The registrations of the beans this context claimed since last asked, which hold them as its listeners left them,
     * wrapped or not.
     *
     * @return The registrations
     */
    List<BeanRegistration<?>> drain() {
        List<BeanRegistration<?>> registrations = new ArrayList<>();
        for (Adopted each = adopted.poll(); each != null; each = adopted.poll()) {
            for (BeanRegistration<?> registration : beanContext.getActiveBeanRegistrations(each.definition().getBeanType())) {
                if (registration.getBeanDefinition() == each.definition() && each.name().equals(registration.getIdentifier().getName())) {
                    registrations.add(registration);
                    break;
                }
            }
        }
        return registrations;
    }

    /**
     * A bean this context claimed.
     *
     * @param definition Its definition in this context
     * @param name The name it is registered under
     */
    private record Adopted(BeanDefinition<?> definition, String name) {
    }
}
