plugins {
    id("spoticraft.library")
}

dependencies {
    implementation(project(":core"))
    // Minecraft ships Gson, so the mod uses the game's copy at runtime and never bundles its own.
    compileOnly(libs.gson)
    compileOnly(libs.jakarta.inject.api)
    testImplementation(libs.gson)
}
