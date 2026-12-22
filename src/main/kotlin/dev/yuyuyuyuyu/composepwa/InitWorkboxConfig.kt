package dev.yuyuyuyuyu.composepwa

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import java.io.File
import java.nio.file.Files

@UntrackedTask(because = "It also creates the files that are missing in the project directory")
abstract class InitWorkboxConfig : DefaultTask() {
    @get:Internal
    abstract val projectDirectory: DirectoryProperty

    @get:Input
    abstract val workboxConfigPath: Property<String>

    @get:Input
    @get:Optional
    abstract val serviceWorkerSourcePath: Property<String>

    @get:Input
    @get:Optional
    abstract val oldWorkboxConfigFileName: Property<String>

    @get:Internal
    abstract val distributionDirectory: DirectoryProperty

    @get:OutputFile
    abstract val generatedWorkboxConfigFile: RegularFileProperty

    @TaskAction
    fun prepareWorkboxConfig() {
        val projectDir = projectDirectory.get().asFile
        oldWorkboxConfigFileName.orNull?.let { oldFileName ->
            failIfOldWorkboxConfigExists(
                projectDir = projectDir,
                oldFileName = oldFileName,
                newConfigPath = workboxConfigPath.get(),
            )
        }

        val workboxConfigFile = projectDir.resolve(workboxConfigPath.get())
        copyBundledFileIfMissing(destFile = workboxConfigFile)
        val serviceWorkerSourceFile = serviceWorkerSourcePath.orNull?.let { projectDir.resolve(it) }
        serviceWorkerSourceFile?.let { copyBundledFileIfMissing(destFile = it) }

        val generatedConfigFile = generatedWorkboxConfigFile.get().asFile
        generatedConfigFile.parentFile.mkdirs()
        generatedConfigFile.writeText(
            generatedWorkboxConfig(
                workboxConfigPath = workboxConfigPath.get(),
                workboxConfigFile = workboxConfigFile,
                distributionDir = distributionDirectory.get().asFile,
                serviceWorkerSourceFile = serviceWorkerSourceFile,
            ),
        )
    }

    private fun copyBundledFileIfMissing(destFile: File) {
        if (destFile.exists()) return
        val bundledFile =
            this::class.java.classLoader.getResource(destFile.name)
                ?: throw GradleException("Error: ${destFile.name} is not found.")
        destFile.parentFile.mkdirs()
        bundledFile.openStream().use { inputStream ->
            Files.copy(inputStream, destFile.toPath())
        }
    }
}
