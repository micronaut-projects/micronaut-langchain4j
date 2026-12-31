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
package io.micronaut.langchain4j.elasticsearch;

import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.elasticsearch.ElasticsearchDecisionModel;
import io.micronaut.langchain4j.annotation.Lang4jConfig;

/**
 * The decision model of the Elasticsearch inference API. It is a module of its own because it takes the
 * {@code ElasticsearchClient} bean, while the embedding store keeps the {@code RestClient} bean.
 *
 * @since 2.5.0
 */
@Lang4jConfig(
    models = @Lang4jConfig.Model(
        kind = DecisionModel.class,
        impl = ElasticsearchDecisionModel.class,
        configRequired = true
    ),
    properties = @Lang4jConfig.Property(
        name = "client",
        injected = true,
        required = true
    )
)
final class ElasticDecisionModule {
}
