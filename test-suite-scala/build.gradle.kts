plugins {
    scala
}

repositories {
    mavenCentral()
}

val scalaVersion = libs.versions.scala.get()

// The examples of the guide, in Scala.
dependencies {
    // The compiler plugin does the work of the annotation processor. It is published once per full Scala version.
    scalaCompilerPlugins("io.micronaut.scala:micronaut-inject-scala_$scalaVersion:${libs.versions.micronaut.scala.get()}")
    // The compiler plugin loads type element visitors from the compile classpath, not from an annotation processor path
    compileOnly(projects.micronautLangchain4jProcessor)
    compileOnly(mnJsonSchema.micronaut.json.schema.processor)
    compileOnly(mnSerde.micronaut.serde.processor)

    implementation(libs.scala3.library)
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
    runtimeOnly(libs.micronaut.runtime.scala)

    testCompileOnly(projects.micronautLangchain4jProcessor)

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

// The compiler plugin runs processors from the compile classpath, so they need their runtime dependencies there, and
// jars rather than classes directories, because they are found through META-INF/services
listOf(configurations.compileClasspath, configurations.testCompileClasspath).forEach { classpath ->
    classpath {
        attributes {
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        }
    }
}

// Gradle derives the compiler from the scala3-library on the classpath, and the compiler plugin only works with the
// Scala version it was built for, so no dependency may change that version. The zinc configuration holds the
// incremental compiler of Gradle, which needs Scala 2.13.
configurations.configureEach {
    if (name != "zinc") {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.scala-lang") {
                useVersion(scalaVersion)
                because("the Micronaut compiler plugin only works with the Scala version it was built for")
            }
        }
    }
}

tasks.withType<ScalaCompile>().configureEach {
    // Without this Gradle asks for Java 8 bytecode, which Scala 3.9 rejects
    scalaCompileOptions.additionalParameters.add("-release:25")
    // The annotation processing API is not among the root modules of every JDK
    scalaCompileOptions.forkOptions.jvmArgs = listOf("--add-modules=java.compiler")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
