package io.github.joaccog.spoticraft.gradle

import java.util.jar.Attributes
import java.util.jar.JarFile
import java.util.jar.JarOutputStream
import java.util.jar.Manifest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import org.gradle.api.artifacts.transform.InputArtifact
import org.gradle.api.artifacts.transform.TransformAction
import org.gradle.api.artifacts.transform.TransformOutputs
import org.gradle.api.artifacts.transform.TransformParameters
import org.gradle.api.attributes.Attribute
import org.gradle.api.file.FileSystemLocation
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity

/**
 * Gives a jar an empty manifest when it has none. ModDevGradle's jar-in-jar task reads the manifest of every
 * nested jar and fails on jars that lack one, such as javax.inject 1.
 */
abstract class AddMissingManifest : TransformAction<TransformParameters.None> {
    @get:InputArtifact
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val inputArtifact: Provider<FileSystemLocation>

    override fun transform(outputs: TransformOutputs) {
        val input = inputArtifact.get().asFile
        if (JarFile(input).use { it.manifest } != null) {
            outputs.file(input)
            return
        }
        val manifest = Manifest().apply { mainAttributes[Attributes.Name.MANIFEST_VERSION] = "1.0" }
        ZipFile(input).use { zip ->
            JarOutputStream(outputs.file(input.name).outputStream(), manifest).use { jar ->
                for (entry in zip.entries()) {
                    jar.putNextEntry(ZipEntry(entry.name).apply { time = entry.time })
                    zip.getInputStream(entry).use { it.copyTo(jar) }
                    jar.closeEntry()
                }
            }
        }
    }

    companion object {
        val HAS_MANIFEST: Attribute<Boolean> =
            Attribute.of("io.github.joaccog.spoticraft.has-manifest", Boolean::class.javaObjectType)
    }
}
