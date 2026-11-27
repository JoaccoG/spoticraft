import io.github.joaccog.spoticraft.gradle.catalog
import io.github.joaccog.spoticraft.gradle.library
import io.github.joaccog.spoticraft.gradle.version
import net.ltgt.gradle.errorprone.errorprone

// Quality gates (ADR-0008): formatting, Error Prone and NullAway in JSpecify mode.
plugins {
    java
    id("com.diffplug.spotless")
    id("net.ltgt.errorprone")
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

dependencies {
    errorprone(catalog.library("errorprone-core"))
    errorprone(catalog.library("nullaway"))
}

tasks.withType<JavaCompile>().configureEach {
    options.errorprone {
        disableWarningsInGeneratedCode = true
        // Dagger and other annotation processors write code that the gates do not own. So do other projects, whose
        // code a module copies under its vendor folder.
        excludedPaths = ".*/build/generated/.*|.*/vendor/.*"
        error("NullAway")
        option("NullAway:AnnotatedPackages", "io.github.joaccog.spoticraft")
        option("NullAway:JSpecifyMode", "true")
    }
}
