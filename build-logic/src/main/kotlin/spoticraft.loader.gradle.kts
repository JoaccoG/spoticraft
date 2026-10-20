// Shared setup for the loader modules: compile the common sources and resources into the loader's jar,
// and ship the licenses with it.
plugins {
    id("spoticraft.java")
}

val commonJava = configurations.create("commonJava") {
    isCanBeResolved = true
    isCanBeConsumed = false
}
val commonResources = configurations.create("commonResources") {
    isCanBeResolved = true
    isCanBeConsumed = false
}

dependencies {
    compileOnly(project(":common"))
    commonJava(project(path = ":common", configuration = "commonJava"))
    commonResources(project(path = ":common", configuration = "commonResources"))
}

tasks.named<JavaCompile>("compileJava") {
    dependsOn(commonJava)
    source(commonJava)
}

tasks.named<ProcessResources>("processResources") {
    from(commonResources)
}

tasks.named<Jar>("jar") {
    from(layout.settingsDirectory.file("LICENSE"), layout.settingsDirectory.file("LICENSE.GPL"))
}
