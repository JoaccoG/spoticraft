plugins {
    id("spoticraft.library")
}

dependencies {
    api(project(":api"))
    // Only the standard annotations: Dagger runs in the modules that assemble the graph (ADR-0003).
    compileOnly(libs.jakarta.inject.api)
}
