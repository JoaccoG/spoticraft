import io.github.joaccog.spoticraft.gradle.catalog
import io.github.joaccog.spoticraft.gradle.version

// Quality gates (ADR-0008): formatting.
plugins {
    java
    id("com.diffplug.spotless")
}

spotless {
    java {
        target("src/*/java/**/*.java")
        palantirJavaFormat(catalog.version("palantir-java-format"))
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
}
