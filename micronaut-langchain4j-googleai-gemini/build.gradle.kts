plugins {
    id("io.micronaut.build.internal.langchain4j-module-provider")
}

dependencies {
    testImplementation(projects.testSuiteUtils)
    testRuntimeOnly(mn.micronaut.http.client)
    testRuntimeOnly(mn.micronaut.jackson.databind)
    implementation(libs.langchain4j.google.ai.gemini) {
        exclude(group = "dev.langchain4j", module = "langchain4j-http-client-jdk")
    }
}
