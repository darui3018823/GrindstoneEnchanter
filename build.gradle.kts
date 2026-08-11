import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.gradle.api.attributes.java.TargetJvmVersion

plugins {
    kotlin("jvm") version "2.2.20"
    id("com.gradleup.shadow") version "9.0.0"
}

group = "com.example.grindstoneenchanter"
version = "1.0.0"

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.2.build.87-stable")
    implementation(kotlin("stdlib"))
}

// Paper 26.2 is compiled for Java 25, while this plugin intentionally emits
// Java 21-compatible bytecode. Request the Java 25 API variant at compile time.
configurations.named("compileClasspath") {
    attributes {
        attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
    }
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    withSourcesJar()
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
}

tasks.processResources {
    filteringCharset = "UTF-8"
    filesMatching("plugin.yml") {
        expand("version" to project.version)
    }
}

tasks.jar {
    archiveClassifier.set("plain")
}

tasks.shadowJar {
    archiveClassifier.set("")
    archiveBaseName.set(project.name)
}

tasks.build {
    dependsOn(tasks.shadowJar)
}
