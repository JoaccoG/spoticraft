import io.github.joaccog.spoticraft.gradle.dataset.ValidateDataset

// The curated dataset (ADR-0007): `check` validates it against its JSON Schemas, unique IDs and references.
plugins {
    base
}

val validateDataset = tasks.register<ValidateDataset>("validateDataset") {
    description = "Checks the dataset against its JSON Schemas, unique IDs and references."
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    dataset = layout.settingsDirectory.dir("dataset")
    report = layout.buildDirectory.file("reports/dataset/problems.txt")
}

tasks.check {
    dependsOn(validateDataset)
}
