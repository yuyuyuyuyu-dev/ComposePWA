package dev.yuyuyuyuyu.composepwa

import com.github.gradle.node.npm.task.NpmTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

@Suppress("unused")
class ComposePwa : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("com.github.node-gradle.node")

        val extension = project.extensions.create(EXTENSION_NAME, ComposePwaExtension::class.java)
        extension.workboxMode.convention(WorkboxMode.GenerateSW)

        WebTarget.entries.forEach { target ->
            registerInitComposePwaTask(project, target, extension)
            registerBuildAsPwaTask(project, target, extension)
            registerCopyWorkboxLibrariesTask(project, target, extension)

            project.tasks.matching { it.name == target.browserDistributionTaskName }.configureEach { task ->
                task.dependsOn(target.initTaskName)
                task.finalizedBy(target.buildAsPwaTaskName, target.copyWorkboxLibrariesTaskName)
            }
        }

        // Gradle may run the two targets' tasks in parallel under the configuration
        // cache, but they share state Gradle cannot see: both init tasks can write to the
        // same resources directory (webMain/commonMain layouts), and both workbox tasks
        // install workbox-cli into the same npx cache entry, corrupting it
        // (TAR_ENTRY_ERROR). Everything here is cheap, so serialize the js pipeline
        // after the wasm one instead of coordinating concurrent writes.
        project.tasks.named(WebTarget.Js.initTaskName).configure { task ->
            task.mustRunAfter(WebTarget.Wasm.initTaskName)
        }
        project.tasks.named(WebTarget.Js.buildAsPwaTaskName).configure { task ->
            task.mustRunAfter(WebTarget.Wasm.buildAsPwaTaskName, WebTarget.Wasm.copyWorkboxLibrariesTaskName)
        }

        registerInitTasksAsResources(project)
    }

    private fun registerInitComposePwaTask(
        project: Project,
        target: WebTarget,
        extension: ComposePwaExtension,
    ) {
        project.tasks.register(target.initTaskName, InitComposePwa::class.java) { task ->
            task.group = TASK_GROUP
            task.description =
                "Deploys the ${target.name} target's PWA assets and tags its index.html."
            task.projectDirectory.set(project.layout.projectDirectory)
            task.candidateResourcesDirPaths.set(target.candidateResourcesDirPaths)
            task.ownResourcesDirPath.set(target.ownResourcesDirPath)
            task.siblingResourcesDirPath.set(target.sibling.ownResourcesDirPath)
            task.workboxFileNames.set(extension.workboxMode.map(target::workboxFileNames))
            task.workboxConfigFileName.set(extension.workboxMode.map(target::workboxConfigFileName))
            task.oldWorkboxConfigFileName.set(extension.workboxMode.map(target::oldWorkboxConfigFileName))
        }
    }

    private fun registerBuildAsPwaTask(
        project: Project,
        target: WebTarget,
        extension: ComposePwaExtension,
    ) {
        val emptyNpmPrefixDir = project.layout.buildDirectory.dir(EMPTY_NPM_PREFIX_DIR_PATH)
        project.tasks.register(target.buildAsPwaTaskName, NpmTask::class.java) { task ->
            task.group = TASK_GROUP
            task.description = "Builds the ${target.name} browser distribution as a PWA."
            task.dependsOn(target.browserDistributionTaskName, target.initTaskName)
            task.npmCommand.set(listOf("exec"))
            task.args.set(
                emptyNpmPrefixDir.zip(extension.workboxMode) { prefixDir, mode ->
                    listOf(
                        "--prefix",
                        prefixDir.asFile.absolutePath,
                        "--",
                        "workbox-cli",
                        mode.command,
                        target.workboxConfigFileName(mode),
                    )
                },
            )
            task.doFirst { emptyNpmPrefixDir.get().asFile.mkdirs() }
        }
    }

    private fun registerCopyWorkboxLibrariesTask(
        project: Project,
        target: WebTarget,
        extension: ComposePwaExtension,
    ) {
        val emptyNpmPrefixDir = project.layout.buildDirectory.dir(EMPTY_NPM_PREFIX_DIR_PATH)
        val copiedLibrariesParentDir =
            project.layout.buildDirectory.dir("$COPIED_WORKBOX_LIBRARIES_DIR_PATH/${target.targetName}")
        val browserDistributionDir = project.layout.buildDirectory.dir(target.browserDistributionDirPath)
        val workboxMode = extension.workboxMode
        project.tasks.register(target.copyWorkboxLibrariesTaskName, NpmTask::class.java) { task ->
            task.group = TASK_GROUP
            task.description =
                "Copies the Workbox libraries into the ${target.name} browser distribution for injectManifest mode."
            task.dependsOn(target.buildAsPwaTaskName)
            task.onlyIf { workboxMode.get() == WorkboxMode.InjectManifest }
            task.npmCommand.set(listOf("exec"))
            task.args.set(
                emptyNpmPrefixDir.zip(copiedLibrariesParentDir) { prefixDir, librariesParentDir ->
                    listOf(
                        "--prefix",
                        prefixDir.asFile.absolutePath,
                        "--",
                        "workbox-cli",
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
                    browserDistributionDir = browserDistributionDir.get().asFile,
                )
            }
        }
    }

    // Makes each web target's processResources depend on its init task, so the files it
    // deploys take part in that target's resource merge.
    private fun registerInitTasksAsResources(project: Project) {
        project.extensions.configure(KotlinMultiplatformExtension::class.java) { kmpExt ->
            WebTarget.entries.forEach { target ->
                kmpExt.sourceSets.matching { it.name == target.targetSourceSetName }.configureEach { sourceSet ->
                    sourceSet.resources.srcDirs(project.tasks.named(target.initTaskName))
                }
            }
        }
    }

    private companion object {
        const val EXTENSION_NAME = "composePwa"
        const val TASK_GROUP = "ComposePWA"
        const val EMPTY_NPM_PREFIX_DIR_PATH = "composepwa/empty-npm-prefix"
        const val COPIED_WORKBOX_LIBRARIES_DIR_PATH = "composepwa/workbox-libraries"
    }
}
