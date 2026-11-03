package io.github.joaccog.spoticraft.gradle

import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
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
 * Removes the SQLite driver's native libraries for platforms Minecraft Java does not run on (ADR-0007). The driver
 * ships one for each of about twenty platforms; the mod keeps Windows, macOS and Linux on x64 and ARM64. Jars without
 * the driver's natives pass through unchanged.
 */
abstract class KeepMinecraftNatives : TransformAction<TransformParameters.None> {
    @get:InputArtifact
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val inputArtifact: Provider<FileSystemLocation>

    override fun transform(outputs: TransformOutputs) {
        val input = inputArtifact.get().asFile
        val hasNatives = ZipFile(input).use { zip -> zip.entries().asSequence().any { it.name.startsWith(NATIVES) } }
        if (!hasNatives) {
            outputs.file(input)
            return
        }
        ZipFile(input).use { zip ->
            ZipOutputStream(outputs.file(input.name).outputStream()).use { jar ->
                for (entry in zip.entries()) {
                    if (!keeps(entry.name)) {
                        continue
                    }
                    jar.putNextEntry(ZipEntry(entry.name).apply { time = entry.time })
                    zip.getInputStream(entry).use { it.copyTo(jar) }
                    jar.closeEntry()
                }
            }
        }
    }

    private fun keeps(name: String): Boolean {
        if (!name.startsWith(NATIVES)) {
            return true
        }
        // Entries look like org/sqlite/native/<OS>/<arch>/<library>, plus an entry for each folder on the way.
        val path = name.removePrefix(NATIVES).trimEnd('/')
        if (name.endsWith("/")) {
            return path.isEmpty() || KEPT.any { it == path || it.startsWith("$path/") }
        }
        return path.substringBeforeLast('/') in KEPT
    }

    companion object {
        private const val NATIVES = "org/sqlite/native/"
        private val KEPT = listOf(
            "Windows/x86_64", "Windows/aarch64", "Mac/x86_64", "Mac/aarch64", "Linux/x86_64", "Linux/aarch64",
        )

        val MINECRAFT_NATIVES: Attribute<Boolean> =
            Attribute.of("io.github.joaccog.spoticraft.minecraft-natives", Boolean::class.javaObjectType)
    }
}
