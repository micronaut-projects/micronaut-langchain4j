plugins {
    id("io.micronaut.build.internal.langchain4j-module")
}

dependencies {
    api(projects.micronautLangchain4jCore)
    api(libs.langchain4j)
    api(libs.langchain4j.agentic)
    compileOnly(libs.langchain4j.agentic.a2a)
    testImplementation(libs.langchain4j.agentic.a2a)
    testAnnotationProcessor(projects.micronautLangchain4jProcessor)
    testAnnotationProcessor(mnJsonSchema.micronaut.json.schema.processor)
    testImplementation(mnJsonSchema.micronaut.json.schema.utils)
}

micronautBuild {
    binaryCompatibility.enabledAfter("2.2.0")
}
