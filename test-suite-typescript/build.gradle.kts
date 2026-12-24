plugins {
    `java-library`
    id("io.micronaut.build.internal.typescript")
}

repositories {
    mavenCentral()
}

dependencies {
    // The annotation processors go on the classpath of the TypeScript compile tool
    typescriptCompiler(projects.micronautLangchain4jProcessor)
    typescriptCompiler(mnJsonSchema.micronaut.json.schema.processor)

    implementation("io.micronaut:micronaut-context-typescript")
    implementation(mnJsonSchema.micronaut.json.schema.utils)
    implementation(projects.micronautLangchain4jCore)
    implementation(projects.micronautLangchain4jGoogleGenai)
    implementation(mn.reactive.streams)
    implementation(mn.micronaut.http.client.core)
    implementation(projects.micronautLangchain4jAgentic)
    implementation(libs.langchain4j.agentic.mcp)
    implementation(projects.micronautLangchain4jOpenai)

    // for the Java helper of src/test/java
    testAnnotationProcessor(mn.micronaut.inject.java)
    testImplementation(platform(mnTest.boms.testcontainers))
    testImplementation(projects.micronautLangchain4jOllama)
    testImplementation(projects.testSuiteUtils)
    testImplementation(projects.micronautLangchain4jTest)
    testImplementation(mnTest.micronaut.test.junit5)
    testImplementation(libs.testcontainers.junit.jupiter)
    testImplementation(mnTest.junit.jupiter.api)
    testImplementation(mnSerde.micronaut.serde.jackson)

    testRuntimeOnly(mnTest.junit.jupiter.engine)
    testRuntimeOnly(mnTest.junit.platform.launcher)
    testRuntimeOnly(mnLogging.logback.classic)
    testRuntimeOnly(mn.micronaut.http.client)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
