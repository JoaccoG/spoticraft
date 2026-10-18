import io.github.joaccog.spoticraft.gradle.catalog
import io.github.joaccog.spoticraft.gradle.version

// Baseline for every Java module: toolchain, encoding and repositories.
plugins {
    java
}

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(catalog.version("java"))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}
