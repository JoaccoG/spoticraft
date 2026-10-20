import io.github.joaccog.spoticraft.gradle.catalog
import io.github.joaccog.spoticraft.gradle.library

// Plain Java libraries without Minecraft: api, core and infra.
plugins {
    id("spoticraft.java")
    `java-library`
}

dependencies {
    compileOnlyApi(catalog.library("jspecify"))

    testImplementation(platform(catalog.library("junit-bom")))
    testImplementation(catalog.library("junit-jupiter"))
    testImplementation(catalog.library("assertj-core"))
    testRuntimeOnly(catalog.library("junit-platform-launcher"))
}

tasks.test {
    useJUnitPlatform()
}
