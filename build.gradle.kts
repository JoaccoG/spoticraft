plugins {
    id("spoticraft.dataset")
}

// build-logic is an included build, so its own tests run only when the root build asks for them.
tasks.check {
    dependsOn(gradle.includedBuild("build-logic").task(":check"))
}
