package dev.yuyuyuyuyu.composepwa

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.nio.file.Files

@DisableCachingByDefault(because = "Not worth caching")
abstract class InitWorkboxConfig : DefaultTask() {
    @get:Internal
    abstract val projectDirectory: DirectoryProperty

    @get:Input
    @get:Optional
    abstract val oldWorkboxConfigFileName: Property<String>

    @get:Internal
    abstract val distributionDirectory: DirectoryProperty

    @get:Internal
    abstract val generatedWorkboxConfigFile: RegularFileProperty

    @TaskAction
    fun prepareWorkboxConfig() {
        val projectDir = projectDirectory.get().asFile
        oldWorkboxConfigFileName.orNull?.let { oldFileName ->
            failIfOldWorkboxConfigExists(projectDir = projectDir, oldFileName = oldFileName)
        }

        val workboxConfigFile = projectDir.resolve(WORKBOX_CONFIG_FILE_NAME)
        if (!workboxConfigFile.exists()) {
            val bundledConfig =
                this::class.java.classLoader.getResource(WORKBOX_CONFIG_FILE_NAME)
                    ?: throw GradleException("Error: $WORKBOX_CONFIG_FILE_NAME is not found.")
            bundledConfig.openStream().use { inputStream ->
                Files.copy(inputStream, workboxConfigFile.toPath())
            }
        }

        val generatedConfigFile = generatedWorkboxConfigFile.get().asFile
        generatedConfigFile.parentFile.mkdirs()
        generatedConfigFile.writeText(
            generatedWorkboxConfig(
                workboxConfigFile = workboxConfigFile,
                distributionDir = distributionDirectory.get().asFile,
            ),
        )
    }
}
