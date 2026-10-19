import io.github.joaccog.spoticraft.gradle.catalog
import io.github.joaccog.spoticraft.gradle.version

// NeoForge loader module, built with ModDevGradle.
plugins {
    id("spoticraft.loader")
    id("net.neoforged.moddev")
}

neoForge {
    version = catalog.version("neoforge")

    runs {
        register("client") {
            client()
        }
    }

    mods {
        register("spoticraft") {
            sourceSet(sourceSets.main.get())
        }
    }
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand("version" to version)
    }
}
