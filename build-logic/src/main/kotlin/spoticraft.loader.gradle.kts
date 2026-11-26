import io.github.joaccog.spoticraft.gradle.KeepMinecraftNatives
import io.github.joaccog.spoticraft.gradle.catalog
import io.github.joaccog.spoticraft.gradle.library
import io.github.joaccog.spoticraft.gradle.version

// Shared setup for the loader modules: compile the common sources and resources into the loader's jar,
// merge the Minecraft-free modules into it, run Dagger on the whole graph, package the dataset and the art
// under assets/spoticraft so resource packs can override them, and ship the licenses with it.
plugins {
    id("spoticraft.java")
}

// The mod metadata shows the plain version and the jar name leads with the Minecraft version (ADR-0009):
// spoticraft-fabric-26.3-1.2.0.jar
base.archivesName = "spoticraft-${project.name}-${catalog.version("minecraft")}"

val commonJava = configurations.create("commonJava") {
    isCanBeResolved = true
    isCanBeConsumed = false
}
val commonResources = configurations.create("commonResources") {
    isCanBeResolved = true
    isCanBeConsumed = false
}

// api, core and infra are part of the mod itself, so their classes go straight into the loader's jar.
val merged = configurations.create("merged") {
    isCanBeResolved = true
    isCanBeConsumed = false
    isTransitive = false
}
configurations.implementation {
    extendsFrom(merged)
}

dependencies {
    merged(project(":api"))
    merged(project(":core"))
    merged(project(":infra"))
    // Each loader nests the Dagger runtime in the jar (jar-in-jar).
    implementation(catalog.library("dagger"))
    annotationProcessor(catalog.library("dagger-compiler"))

    // The game ships neither the MP3 decoder nor the SQLite driver the merged modules use. Each loader nests them.
    implementation(catalog.library("jlayer"))
    implementation(catalog.library("sqlite-jdbc"))

    compileOnly(project(":common"))
    commonJava(project(path = ":common", configuration = "commonJava"))
    commonResources(project(path = ":common", configuration = "commonResources"))
}

// The SQLite driver carries natives for about twenty platforms. Each loader asks for this attribute on the
// configuration it nests jars from, so the jar keeps only those for the platforms Minecraft runs on.
val minecraftNatives = KeepMinecraftNatives.MINECRAFT_NATIVES
dependencies {
    attributesSchema.attribute(minecraftNatives)
    artifactTypes.named("jar") {
        attributes.attribute(minecraftNatives, false)
    }
    registerTransform(KeepMinecraftNatives::class) {
        from.attribute(minecraftNatives, false)
        to.attribute(minecraftNatives, true)
    }
}

tasks.named<JavaCompile>("compileJava") {
    dependsOn(commonJava)
    source(commonJava)
}

tasks.named<ProcessResources>("processResources") {
    from(commonResources)
    from(layout.settingsDirectory.dir("dataset")) {
        exclude("README.md")
        into("assets/spoticraft/dataset")
    }
    from(layout.settingsDirectory.dir("art")) {
        exclude("README.md")
        into("assets/spoticraft/textures")
    }
}

interface ArchiveServices {
    @get:Inject
    val archives: ArchiveOperations
}

tasks.named<Jar>("jar") {
    from(layout.settingsDirectory.file("LICENSE"), layout.settingsDirectory.file("LICENSE.GPL"))
    val archives = objects.newInstance<ArchiveServices>().archives
    from(merged.elements.map { jars -> jars.map { archives.zipTree(it) } }) {
        exclude("META-INF/MANIFEST.MF")
    }
}
