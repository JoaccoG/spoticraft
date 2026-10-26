plugins {
    id("spoticraft.common")
}

dependencies {
    // Minecraft pins its own JSpecify strictly, so core's newer one stays out.
    implementation(project(":core")) {
        exclude(group = "org.jspecify")
    }
}
