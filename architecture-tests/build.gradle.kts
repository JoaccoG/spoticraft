// Test-only module: ArchUnit rules that guard the module boundaries (ADR-0002).
plugins {
    id("spoticraft.java")
}

dependencies {
    testCompileOnly(libs.jspecify)
    testImplementation(project(":api"))
    testImplementation(project(":core"))
    testImplementation(project(":infra"))
    // Only common's own classes: its Minecraft dependencies are not needed to inspect them.
    testImplementation(project(":common")) { isTransitive = false }

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.archunit.junit5)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
