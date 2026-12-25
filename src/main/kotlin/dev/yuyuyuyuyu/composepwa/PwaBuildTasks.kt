package dev.yuyuyuyuyu.composepwa

import com.github.gradle.node.npm.task.NpmTask
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider

internal const val COMPOSE_PWA_TASK_GROUP = "ComposePWA"
internal const val PINNED_WORKBOX_CLI = "workbox-cli@7.4.1"
private const val EMPTY_NPM_PREFIX_DIR_PATH = "composepwa/empty-npm-prefix"
private const val COPIED_WORKBOX_LIBRARIES_DIR_PATH = "composepwa/workbox-libraries"
private const val GENERATED_WORKBOX_CONFIG_DIR_PATH = "composepwa/workbox-config"

internal fun registerPwaBuildTasks(
    project: Project,
    pwaBuild: PwaBuild,
    workboxMode: Provider<WorkboxMode>,
) {
    registerInitWorkboxConfigTask(project = project, pwaBuild = pwaBuild, workboxMode = workboxMode)
    registerBuildAsPwaTask(project = project, pwaBuild = pwaBuild, workboxMode = workboxMode)
    registerCopyWorkboxLibrariesTask(project = project, pwaBuild = pwaBuild, workboxMode = workboxMode)

    project.tasks.matching { it.name == pwaBuild.distributionTaskName }.configureEach { task ->
        task.finalizedBy(pwaBuild.buildAsPwaTaskName, pwaBuild.copyWorkboxLibrariesTaskName)
    }
}

private fun registerInitWorkboxConfigTask(
    project: Project,
    pwaBuild: PwaBuild,
    workboxMode: Provider<WorkboxMode>,
) {
    project.tasks.register(pwaBuild.initWorkboxConfigTaskName, InitWorkboxConfig::class.java) { task ->
        task.group = COMPOSE_PWA_TASK_GROUP
        task.description = "Prepares the Workbox config for the output of ${pwaBuild.distributionTaskName}."
        task.projectDirectory.set(project.layout.projectDirectory)
        task.workboxConfigPath.set(workboxMode.map { it.workboxConfigPath })
        task.serviceWorkerSourcePath.set(workboxMode.map { it.serviceWorkerSourcePath })
        task.distributionDirectory.set(distributionDirectory(project = project, pwaBuild = pwaBuild))
        task.generatedWorkboxConfigFile.set(generatedWorkboxConfigFile(project = project, pwaBuild = pwaBuild))
    }
}

private fun registerBuildAsPwaTask(
    project: Project,
    pwaBuild: PwaBuild,
    workboxMode: Provider<WorkboxMode>,
) {
    val emptyNpmPrefixDir = project.layout.buildDirectory.dir(EMPTY_NPM_PREFIX_DIR_PATH)
    val generatedWorkboxConfigFile = generatedWorkboxConfigFile(project = project, pwaBuild = pwaBuild)
    val distributionDir = distributionDirectory(project = project, pwaBuild = pwaBuild)
    project.tasks.register(pwaBuild.buildAsPwaTaskName, NpmTask::class.java) { task ->
        task.group = COMPOSE_PWA_TASK_GROUP
        task.description = "Builds the output of ${pwaBuild.distributionTaskName} as a PWA."
        task.dependsOn(pwaBuild.distributionTaskName, pwaBuild.initWorkboxConfigTaskName)
        task.npmCommand.set(listOf("exec"))
        task.args.set(
            workboxMode.map { mode ->
                listOf(
                    "--prefix",
                    emptyNpmPrefixDir.get().asFile.absolutePath,
                    "--",
                    PINNED_WORKBOX_CLI,
                    mode.command,
                    generatedWorkboxConfigFile.get().asFile.absolutePath,
                )
            },
        )
        task.doFirst {
            emptyNpmPrefixDir.get().asFile.mkdirs()
            deleteOldServiceWorker(browserDistributionDir = distributionDir.get().asFile)
        }
        task.doLast {
            placeOldServiceWorkerThatLoadsNewOne(browserDistributionDir = distributionDir.get().asFile)
        }
    }
}

private fun registerCopyWorkboxLibrariesTask(
    project: Project,
    pwaBuild: PwaBuild,
    workboxMode: Provider<WorkboxMode>,
) {
    val emptyNpmPrefixDir = project.layout.buildDirectory.dir(EMPTY_NPM_PREFIX_DIR_PATH)
    val copiedLibrariesParentDir =
        project.layout.buildDirectory.dir(
            "$COPIED_WORKBOX_LIBRARIES_DIR_PATH/${pwaBuild.copiedWorkboxLibrariesDirName}",
        )
    val distributionDir = distributionDirectory(project = project, pwaBuild = pwaBuild)
    project.tasks.register(pwaBuild.copyWorkboxLibrariesTaskName, NpmTask::class.java) { task ->
        task.group = COMPOSE_PWA_TASK_GROUP
        task.description =
            "Copies the Workbox libraries into the output of ${pwaBuild.distributionTaskName} " +
            "for injectManifest mode."
        task.dependsOn(pwaBuild.buildAsPwaTaskName)
        task.onlyIf { workboxMode.get() == WorkboxMode.InjectManifest }
        task.npmCommand.set(listOf("exec"))
        task.args.set(
            emptyNpmPrefixDir.zip(copiedLibrariesParentDir) { prefixDir, librariesParentDir ->
                listOf(
                    "--prefix",
                    prefixDir.asFile.absolutePath,
                    "--",
                    PINNED_WORKBOX_CLI,
                    "copyLibraries",
                    librariesParentDir.asFile.absolutePath,
                )
            },
        )
        task.doFirst {
            emptyNpmPrefixDir.get().asFile.mkdirs()
            copiedLibrariesParentDir.get().asFile.deleteRecursively()
        }
        task.doLast {
            placeWorkboxLibraries(
                copiedLibrariesParentDir = copiedLibrariesParentDir.get().asFile,
                browserDistributionDir = distributionDir.get().asFile,
            )
        }
    }
}

private fun distributionDirectory(
    project: Project,
    pwaBuild: PwaBuild,
): Provider<Directory> =
    project.layout.dir(
        project.provider {
            project.tasks
                .getByName(pwaBuild.distributionTaskName)
                .outputs.files.singleFile
        },
    )

private fun generatedWorkboxConfigFile(
    project: Project,
    pwaBuild: PwaBuild,
): Provider<RegularFile> =
    project.layout.buildDirectory.file(
        "$GENERATED_WORKBOX_CONFIG_DIR_PATH/${pwaBuild.generatedWorkboxConfigFileName}",
    )
