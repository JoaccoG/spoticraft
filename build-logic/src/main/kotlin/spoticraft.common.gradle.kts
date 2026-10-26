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
    // Tests load common's classes, which reach Minecraft's libraries such as SLF4J.
    addModdingDependenciesTo(sourceSets.test.get())
}

dependencies {
    // Only the annotations. Dagger must not run on these sources here: the loaders compile them again and
    // skip any factory they find on the classpath, so it would be missing from their jars.
    compileOnly(catalog.library("dagger"))

    // Tests build small graphs with fakes (ADR-0003), so Dagger runs on them here.
    testImplementation(catalog.library("dagger"))
    testAnnotationProcessor(catalog.library("dagger-compiler"))
    testImplementation(platform(catalog.library("junit-bom")))
    testImplementation(catalog.library("junit-jupiter"))
    testImplementation(catalog.library("assertj-core"))
    testRuntimeOnly(catalog.library("junit-platform-launcher"))
}

tasks.test {
    useJUnitPlatform()
    // Minecraft's logging writes a logs folder into the working directory, so tests run inside build.
    val runDirectory = layout.buildDirectory.dir("test-run").get().asFile
    workingDir = runDirectory
    doFirst { runDirectory.mkdirs() }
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
