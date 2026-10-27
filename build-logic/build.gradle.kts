plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.gradle.errorprone)
    implementation(libs.gradle.fabric.loom)
    implementation(libs.gradle.moddevgradle)
    implementation(libs.gradle.spotless)
    implementation(libs.json.schema.validator)
}
