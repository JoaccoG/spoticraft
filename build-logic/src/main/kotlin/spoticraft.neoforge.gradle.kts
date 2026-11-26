import io.github.joaccog.spoticraft.gradle.AddMissingManifest
import io.github.joaccog.spoticraft.gradle.KeepMinecraftNatives
import io.github.joaccog.spoticraft.gradle.catalog
import io.github.joaccog.spoticraft.gradle.library
import io.github.joaccog.spoticraft.gradle.version

// NeoForge loader module, built with ModDevGradle.
plugins {
    id("spoticraft.loader")
    id("net.neoforged.moddev")
}

// api, core and infra are merged into the mod's jar (spoticraft.loader), so the dev runs load them as part of
// the mod too. Loaded from the classpath, their packages would be split between two modules.
val mergedProjects = configurations["merged"].dependencies.withType<ProjectDependency>().map { it.path }
mergedProjects.forEach { evaluationDependsOn(it) }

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
            mergedProjects.forEach { sourceSet(project(it).the<SourceSetContainer>()["main"]) }
        }
    }
}

// Jar-in-jar nests only what it is given, so the Dagger runtime's own dependencies are listed too.
dependencies {
    jarJar(catalog.library("dagger"))
    jarJar(catalog.library("jakarta-inject-api"))
    jarJar(catalog.library("javax-inject"))
    jarJar(catalog.library("jlayer"))
    jarJar(catalog.library("sqlite-jdbc"))
}

// javax.inject 1 ships without a manifest, which ModDevGradle's jar-in-jar cannot read.
val hasManifest = AddMissingManifest.HAS_MANIFEST
dependencies {
    attributesSchema.attribute(hasManifest)
    artifactTypes.named("jar") {
        attributes.attribute(hasManifest, false)
    }
    registerTransform(AddMissingManifest::class) {
        from.attribute(hasManifest, false)
        to.attribute(hasManifest, true)
    }
}
configurations.named("jarJar") {
    attributes.attribute(hasManifest, true)
    attributes.attribute(KeepMinecraftNatives.MINECRAFT_NATIVES, true)
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand("version" to version)
    }
}
