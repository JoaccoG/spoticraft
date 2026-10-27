package io.github.joaccog.spoticraft.gradle.dataset

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Fails the build when the dataset breaks its schemas or its references, and lists every problem. */
@CacheableTask
abstract class ValidateDataset : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val dataset: DirectoryProperty

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun validate() {
        val problems = DatasetValidator(dataset.get().asFile.toPath()).validate()
        report.get().asFile.writeText(problems.joinToString("") { "$it\n" })
        if (problems.isNotEmpty()) {
            val list = problems.joinToString("\n") { "  - $it" }
            throw GradleException("The dataset has ${problems.size} problem(s):\n$list")
        }
    }
}
