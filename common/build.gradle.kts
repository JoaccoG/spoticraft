plugins {
    id("spoticraft.common")
}

dependencies {
    // Minecraft pins its own JSpecify strictly, so the newer one of core and infra stays out.
    implementation(project(":core")) {
        exclude(group = "org.jspecify")
    }
    implementation(project(":infra")) {
        exclude(group = "org.jspecify")
    }
}
