plugins {
    id("io.micronaut.build.internal.scala")
}

repositories {
    mavenCentral()
}

// The examples of the guide, in Scala. The Scala plugin adds the compiler plugin, the Scala library and
// micronaut-runtime-scala, in the versions of the catalog.
dependencies {
    scalaAnnotationProcessor(projects.micronautLangchain4jProcessor)
    scalaAnnotationProcessor(mnJsonSchema.micronaut.json.schema.processor)
    scalaAnnotationProcessor(mnSerde.micronaut.serde.processor)

    implementation(mnJsonSchema.micronaut.json.schema.utils)
    implementation(projects.micronautLangchain4jCore)
    implementation(projects.micronautLangchain4jGoogleGenai)
    implementation(mn.reactive.streams)
    implementation(mn.micronaut.http.client.core)
    implementation(projects.micronautLangchain4jAgentic)
    implementation(libs.langchain4j.agentic.mcp)
    implementation(projects.micronautLangchain4jOpenai)
    // Reads the answers of the models into case classes, which Jackson cannot create
    implementation(projects.micronautLangchain4jSerde)

    testScalaAnnotationProcessor(projects.micronautLangchain4jProcessor)

    testImplementation(platform(mnTest.boms.testcontainers))
    testImplementation(platform(libs.boms.langchain4j))
    testImplementation(projects.micronautLangchain4jOllama)
    testImplementation(projects.testSuiteUtils)
    testImplementation(projects.micronautLangchain4jTest)
    testImplementation(libs.langchain4j.reactor)
    testImplementation(libs.langchain4j.skills)
    testImplementation(mnTest.micronaut.test.junit5)
    testImplementation(mnTest.junit.jupiter.api)
    testImplementation(libs.testcontainers.junit.jupiter)

    testRuntimeOnly(mn.micronaut.http.client)
    testRuntimeOnly(mnLogging.logback.classic)
    testRuntimeOnly(mnTest.junit.jupiter.engine)
    testRuntimeOnly(mnTest.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
