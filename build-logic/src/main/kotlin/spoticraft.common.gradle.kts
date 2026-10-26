import io.github.joaccog.spoticraft.gradle.catalog
import io.github.joaccog.spoticraft.gradle.library
import io.github.joaccog.spoticraft.gradle.version

// Loader-independent Minecraft code, compiled against vanilla through NeoForm.
// Its sources are compiled again into each loader's jar (see spoticraft.loader).
// JSpecify comes with Minecraft itself, so it is not declared here.
plugins {
    id("spoticraft.java")
    id("net.neoforged.moddev")
}

neoForge {
    neoFormVersion = catalog.version("neoform")
}

// Only the annotations: the loaders compile these sources again and run Dagger on them.
dependencies {
    compileOnly(catalog.library("dagger"))
}

val commonJava = configurations.create("commonJava") {
    isCanBeResolved = false
    isCanBeConsumed = true
}
val commonResources = configurations.create("commonResources") {
    isCanBeResolved = false
    isCanBeConsumed = true
}

artifacts {
    add(commonJava.name, sourceSets.main.map { it.java.sourceDirectories.singleFile })
    add(commonResources.name, sourceSets.main.map { it.resources.sourceDirectories.singleFile })
}
