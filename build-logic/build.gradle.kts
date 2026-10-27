plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.gradle.errorprone)
    implementation(libs.gradle.fabric.loom)
    implementation(libs.gradle.moddevgradle)
    implementation(libs.gradle.spotless)
    implementation(libs.json.schema.validator)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj.core)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
    // The tests check sample datasets against the real schemas.
    val schemas = layout.projectDirectory.dir("../dataset/schemas")
    inputs.dir(schemas).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("spoticraft.dataset.schemas", schemas.asFile.absolutePath)
}
