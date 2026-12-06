package dev.yuyuyuyuyu.composepwa

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

@Suppress("unused")
class ComposePwa : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("com.github.node-gradle.node")

        val extension = project.extensions.create(EXTENSION_NAME, ComposePwaExtension::class.java)
        extension.workboxMode.convention(WorkboxMode.GenerateSW)

        WebTarget.entries.forEach { target ->
            registerInitComposePwaTask(project, target)
            registerPwaBuildTasks(project = project, pwaBuild = target.pwaBuild, workboxMode = extension.workboxMode)
            project.tasks.named(target.initWorkboxConfigTaskName, InitWorkboxConfig::class.java).configure { task ->
                task.oldWorkboxConfigFileName.set(extension.workboxMode.map(target::oldWorkboxConfigFileName))
            }

            project.tasks.matching { it.name == target.browserDistributionTaskName }.configureEach { task ->
                task.dependsOn(target.initTaskName, target.initWorkboxConfigTaskName)
            }
        }

        registerCompatibilityTasks(project = project, workboxMode = extension.workboxMode)

        // Gradle may run the two targets' tasks in parallel under the configuration
        // cache, but they share state Gradle cannot see: both init tasks can write to the
        // same resources directory (webMain/commonMain layouts), and both workbox tasks
        // install workbox-cli into the same npx cache entry, corrupting it
        // (TAR_ENTRY_ERROR). Everything here is cheap, so serialize the js pipeline
        // after the wasm one instead of coordinating concurrent writes.
        project.tasks.named(WebTarget.Js.initTaskName).configure { task ->
            task.mustRunAfter(WebTarget.Wasm.initTaskName)
        }
        project.tasks.named(WebTarget.Js.initWorkboxConfigTaskName).configure { task ->
            task.mustRunAfter(WebTarget.Wasm.initWorkboxConfigTaskName)
        }
        project.tasks.named(WebTarget.Js.buildAsPwaTaskName).configure { task ->
            task.mustRunAfter(WebTarget.Wasm.buildAsPwaTaskName, WebTarget.Wasm.copyWorkboxLibrariesTaskName)
        }

        registerInitTasksAsResources(project)
    }

    private fun registerInitComposePwaTask(
        project: Project,
        target: WebTarget,
    ) {
        project.tasks.register(target.initTaskName, InitComposePwa::class.java) { task ->
            task.group = COMPOSE_PWA_TASK_GROUP
            task.description =
                "Deploys the ${target.name} target's PWA assets and tags its index.html."
            task.projectDirectory.set(project.layout.projectDirectory)
            task.candidateResourcesDirPaths.set(target.candidateResourcesDirPaths)
            task.ownResourcesDirPath.set(target.ownResourcesDirPath)
            task.siblingResourcesDirPath.set(target.sibling.ownResourcesDirPath)
        }
    }

    private fun registerCompatibilityTasks(
        project: Project,
        workboxMode: Provider<WorkboxMode>,
    ) {
        registerPwaBuildTasks(project = project, pwaBuild = COMPATIBILITY_PWA_BUILD, workboxMode = workboxMode)
        listOf(
            COMPATIBILITY_PWA_BUILD.initWorkboxConfigTaskName,
            COMPATIBILITY_PWA_BUILD.buildAsPwaTaskName,
            COMPATIBILITY_PWA_BUILD.copyWorkboxLibrariesTaskName,
        ).forEach { taskName ->
            project.tasks.named(taskName).configure { task ->
                skipWhenCompatibilityOutputIsEmpty(project = project, task = task)
            }
        }

        project.tasks.matching { it.name == COMPATIBILITY_PWA_BUILD.distributionTaskName }.configureEach { task ->
            task.mustRunAfter(
                WebTarget.entries.flatMap { listOf(it.buildAsPwaTaskName, it.copyWorkboxLibrariesTaskName) },
            )
        }
    }

    private fun skipWhenCompatibilityOutputIsEmpty(
        project: Project,
        task: Task,
    ) {
        task.inputs
            .files(
                project.tasks
                    .named(COMPATIBILITY_PWA_BUILD.distributionTaskName)
                    .map { it.outputs.files.asFileTree },
            ).withPropertyName("compatibilityDistribution")
            .skipWhenEmpty()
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
        val COMPATIBILITY_PWA_BUILD =
            PwaBuild(
                distributionTaskName = "composeCompatibilityBrowserDistribution",
                initWorkboxConfigTaskName = "initWorkboxConfigForCompatibility",
                buildAsPwaTaskName = "buildCompatibilityAsPwa",
                copyWorkboxLibrariesTaskName = "copyWorkboxLibrariesForCompatibility",
                generatedWorkboxConfigFileName = "workbox-config-for-compatibility.cjs",
                copiedWorkboxLibrariesDirName = "compatibility",
            )
    }
}
