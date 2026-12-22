package dev.yuyuyuyuyu.composepwa.nonspec.support

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.gradle.testkit.runner.BuildResult
import java.io.File

class NonSpecWebApp private constructor(
    projectDir: File,
    usesInjectManifest: Boolean,
) : WebApp(projectDir = projectDir, usesInjectManifest = usesInjectManifest) {
    fun writeIndexHtml(
        sourceSetName: String,
        html: String,
    ) {
        write(relativePath = "src/$sourceSetName/resources/index.html", content = html)
    }

    fun append(
        relativePath: String,
        content: String,
    ) {
        projectDir.resolve(relativePath).apply { parentFile.mkdirs() }.appendText(content)
    }

    fun removeJsTarget() {
        replaceText(relativePath = "build.gradle.kts", oldText = JS_TARGET, newText = "")
    }

    fun runTasks(
        vararg taskNames: String,
        extraEnvironment: Map<String, String>,
    ): BuildResult = runner(taskNames = taskNames).withEnvironment(System.getenv() + extraEnvironment).build()

    fun runTasksExpectingFailure(vararg taskNames: String): BuildResult = runner(taskNames = taskNames).buildAndFail()

    companion object {
        private val JS_TARGET =
            """
            |    js {
            |        browser()
            |        binaries.executable()
            |    }
            |
            |
            """.trimMargin()

        fun create(
            projectDir: File,
            usesInjectManifest: Boolean = false,
        ): NonSpecWebApp = NonSpecWebApp(projectDir = projectDir, usesInjectManifest = usesInjectManifest)
    }
}
