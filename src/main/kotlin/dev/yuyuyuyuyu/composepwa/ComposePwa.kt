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
            registerInitComposePwaTask(project = project, target = target, workboxMode = extension.workboxMode)
            registerPwaBuildTasks(project = project, pwaBuild = target.pwaBuild, workboxMode = extension.workboxMode)
            project.tasks.named(target.initWorkboxConfigTaskName).configure { task ->
                task.dependsOn(target.initTaskName)
            }

            project.tasks.matching { it.name == target.browserDistributionTaskName }.configureEach { task ->
                task.dependsOn(target.initTaskName, target.initWorkboxConfigTaskName)
            }
        }

        registerCompatibilityTasks(project = project, workboxMode = extension.workboxMode)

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
        workboxMode: Provider<WorkboxMode>,
    ) {
        project.tasks.register(target.initTaskName, InitComposePwa::class.java) { task ->
            task.group = COMPOSE_PWA_TASK_GROUP
            task.description =
                "Sets up the project as a PWA, and restores the ${target.name} target's missing PWA files."
            task.projectDirectory.set(project.layout.projectDirectory)
            task.webTargetName.set(target.name)
            task.declaredWebTargetNames.set(
                project.provider {
                    WebTarget.entries.filter { it.browserDistributionTaskName in project.tasks.names }.map { it.name }
                },
            )
            task.workboxConfigPath.set(workboxMode.map { it.workboxConfigPath })
            task.serviceWorkerSourcePath.set(workboxMode.map { it.serviceWorkerSourcePath })
            task.oldWorkboxConfigFileName.set(workboxMode.map(target::oldWorkboxConfigFileName))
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
