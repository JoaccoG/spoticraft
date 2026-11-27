plugins {
    id("spoticraft.library")
}

dependencies {
    implementation(project(":core"))
    // Minecraft ships Gson, so the mod uses the game's copy at runtime and never bundles its own.
    compileOnly(libs.gson)
    // The same goes for JOrbis, the Ogg Vorbis decoder the game plays its own music with.
    compileOnly(libs.jorbis)
    compileOnly(libs.jakarta.inject.api)
    implementation(libs.jlayer)
    implementation(libs.sqlite.jdbc)
    testImplementation(libs.gson)
    testImplementation(libs.jorbis)
}

// The FLAC decoder of Project Nayuki, copied as it is (ADR-0012).
sourceSets.main {
    java.srcDir("vendor/nayuki-flac/src")
}
