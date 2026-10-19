import io.github.joaccog.spoticraft.gradle.catalog
import io.github.joaccog.spoticraft.gradle.library

// Fabric loader module, built with Loom's non-remapping plugin (Minecraft 26.x ships unobfuscated).
plugins {
    id("spoticraft.loader")
    id("net.fabricmc.fabric-loom")
}

dependencies {
    minecraft(catalog.library("minecraft"))
    implementation(catalog.library("fabric-loader"))
    implementation(catalog.library("fabric-api"))
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}
