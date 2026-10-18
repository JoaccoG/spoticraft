import io.github.joaccog.spoticraft.gradle.catalog
import io.github.joaccog.spoticraft.gradle.library

// Plain Java libraries without Minecraft: api, core and infra.
plugins {
    id("spoticraft.java")
    `java-library`
}

dependencies {
    compileOnlyApi(catalog.library("jspecify"))
}
