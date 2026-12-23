package dev.yuyuyuyuyu.composepwa

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask

@UntrackedTask(because = "It only writes one small file")
abstract class InitWorkboxConfig : DefaultTask() {
    @get:Internal
    abstract val projectDirectory: DirectoryProperty

    @get:Input
    abstract val workboxConfigPath: Property<String>

    @get:Input
    @get:Optional
    abstract val serviceWorkerSourcePath: Property<String>

    @get:Internal
    abstract val distributionDirectory: DirectoryProperty

    @get:OutputFile
    abstract val generatedWorkboxConfigFile: RegularFileProperty

    @TaskAction
    fun prepareWorkboxConfig() {
        val projectDir = projectDirectory.get().asFile
        val generatedConfigFile = generatedWorkboxConfigFile.get().asFile
        generatedConfigFile.parentFile.mkdirs()
        generatedConfigFile.writeText(
            generatedWorkboxConfig(
                workboxConfigPath = workboxConfigPath.get(),
                workboxConfigFile = projectDir.resolve(workboxConfigPath.get()),
                distributionDir = distributionDirectory.get().asFile,
                serviceWorkerSourceFile = serviceWorkerSourcePath.orNull?.let { projectDir.resolve(it) },
            ),
        )
    }
}
