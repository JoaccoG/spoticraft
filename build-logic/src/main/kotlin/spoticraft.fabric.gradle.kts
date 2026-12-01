import io.github.joaccog.spoticraft.gradle.KeepMinecraftNatives
import io.github.joaccog.spoticraft.gradle.catalog
import io.github.joaccog.spoticraft.gradle.library

// Fabric loader module, built with Loom's non-remapping plugin (Minecraft 26.x ships unobfuscated).
plugins {
    id("spoticraft.loader")
    id("net.fabricmc.fabric-loom")
}

repositories {
    maven("https://maven.terraformersmc.com/releases/") {
        name = "TerraformersMC"
        content { includeGroup("com.terraformersmc") }
    }
}

dependencies {
    minecraft(catalog.library("minecraft"))
    implementation(catalog.library("fabric-loader"))
    implementation(catalog.library("fabric-api"))
    // Mod Menu is optional: Spoticraft builds against it and runs with it in development, and never nests it.
    compileOnly(catalog.library("modmenu"))
    localRuntime(catalog.library("modmenu"))

    // Jar-in-jar nests only what it is given, so the Dagger runtime's own dependencies are listed too.
    include(catalog.library("dagger"))
    include(catalog.library("jakarta-inject-api"))
    include(catalog.library("javax-inject"))
    include(catalog.library("jlayer"))
    include(catalog.library("sqlite-jdbc"))
}

// Loom resolves the jars to nest through its own includeInternal configuration.
configurations.named("includeInternal") {
    attributes.attribute(KeepMinecraftNatives.MINECRAFT_NATIVES, true)
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}
