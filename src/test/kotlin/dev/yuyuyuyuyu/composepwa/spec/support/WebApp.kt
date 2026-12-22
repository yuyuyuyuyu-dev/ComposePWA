package dev.yuyuyuyuyu.composepwa.spec.support

import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import java.io.File
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.file.StandardOpenOption

open class WebApp protected constructor(
    val projectDir: File,
    usesInjectManifest: Boolean,
) {
    init {
        write(relativePath = "settings.gradle.kts", content = settingsScript())
        write(relativePath = "build.gradle.kts", content = buildScript(usesInjectManifest = usesInjectManifest))
        write(relativePath = "gradle.properties", content = GRADLE_PROPERTIES)
        write(relativePath = "src/webMain/kotlin/main.kt", content = MAIN_KT)
    }

    fun resourcesDir(sourceSetName: String): File = projectDir.resolve("src/$sourceSetName/resources")

    fun writeIndexHtml(sourceSetName: String) {
        write(relativePath = "src/$sourceSetName/resources/index.html", content = INDEX_HTML)
    }

    fun write(
        relativePath: String,
        content: String,
    ) {
        projectDir.resolve(relativePath).apply { parentFile.mkdirs() }.writeText(content)
    }

    fun replaceText(
        relativePath: String,
        oldText: String,
        newText: String,
    ) {
        val file = projectDir.resolve(relativePath)
        val content = file.readText()
        check(oldText in content) { "$relativePath does not contain $oldText" }
        file.writeText(content.replace(oldText, newText))
    }

    fun runTasks(vararg taskNames: String): BuildResult = runner(taskNames = taskNames).build()

    protected fun runner(vararg taskNames: String): GradleRunner =
        GradleRunner
            .create()
            .withProjectDir(projectDir)
            .withTestKitDir(testKitDir)
            .withArguments(*taskNames)
            .forwardOutput()

    companion object {
        private val pluginUnderTestRepository = System.getProperty("composePwa.pluginUnderTestRepository")
        private val composePwaVersion = System.getProperty("composePwa.version")

        private val testKitDirLock: Pair<File, FileLock> by lazy { lockUnusedTestKitDir() }
        private val testKitDir: File get() = testKitDirLock.first

        private fun lockUnusedTestKitDir(): Pair<File, FileLock> {
            val testKitRoot = File(System.getProperty("composePwa.testKitRoot")).apply { mkdirs() }
            return generateSequence(0) { it + 1 }.firstNotNullOf { slot ->
                val channel =
                    FileChannel.open(
                        testKitRoot.resolve("test-kit-$slot.lock").toPath(),
                        StandardOpenOption.CREATE,
                        StandardOpenOption.WRITE,
                    )
                channel.tryLock()?.let { lock -> testKitRoot.resolve("test-kit-$slot") to lock } ?: run {
                    channel.close()
                    null
                }
            }
        }

        fun create(
            projectDir: File,
            usesInjectManifest: Boolean = false,
        ): WebApp = WebApp(projectDir = projectDir, usesInjectManifest = usesInjectManifest)

        private fun settingsScript(): String =
            """
            rootProject.name = "web-app"

            pluginManagement {
                repositories {
                    maven("$pluginUnderTestRepository")
                    mavenCentral()
                    gradlePluginPortal()
                }
            }

            dependencyResolutionManagement {
                repositories {
                    google()
                    mavenCentral()
                }
            }

            """.trimIndent()

        private fun buildScript(usesInjectManifest: Boolean): String =
            buildString {
                if (usesInjectManifest) {
                    appendLine("import dev.yuyuyuyuyu.composepwa.ExperimentalInjectManifest")
                    appendLine("import dev.yuyuyuyuyu.composepwa.WorkboxMode")
                }
                appendLine("import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl")
                appendLine()
                appendLine("plugins {")
                appendLine("""    kotlin("multiplatform") version "2.4.0"""")
                appendLine("""    id("org.jetbrains.compose") version "1.11.1"""")
                appendLine("""    id("org.jetbrains.kotlin.plugin.compose") version "2.4.0"""")
                appendLine("""    id("dev.yuyuyuyuyu.composepwa") version "$composePwaVersion"""")
                appendLine("}")
                appendLine()
                appendLine("kotlin {")
                appendLine("    js {")
                appendLine("        browser()")
                appendLine("        binaries.executable()")
                appendLine("    }")
                appendLine()
                appendLine("    @OptIn(ExperimentalWasmDsl::class)")
                appendLine("    wasmJs {")
                appendLine("        browser()")
                appendLine("        binaries.executable()")
                appendLine("    }")
                appendLine()
                appendLine("    sourceSets {")
                appendLine("        commonMain.dependencies {")
                appendLine("            implementation(compose.runtime)")
                appendLine("            implementation(compose.foundation)")
                appendLine("            implementation(compose.ui)")
                appendLine("        }")
                appendLine("    }")
                appendLine("}")
                if (usesInjectManifest) {
                    appendLine()
                    appendLine("@OptIn(ExperimentalInjectManifest::class)")
                    appendLine("composePwa {")
                    appendLine("    workboxMode = WorkboxMode.InjectManifest")
                    appendLine("}")
                }
            }

        private val GRADLE_PROPERTIES =
            """
            kotlin.code.style=official
            kotlin.daemon.jvmargs=-Xmx3072M

            org.gradle.jvmargs=-Xmx3072M -Dfile.encoding=UTF-8
            org.gradle.configuration-cache=true
            org.gradle.caching=true

            """.trimIndent()

        private val MAIN_KT =
            """
            import androidx.compose.foundation.text.BasicText
            import androidx.compose.ui.ExperimentalComposeUiApi
            import androidx.compose.ui.window.ComposeViewport

            @OptIn(ExperimentalComposeUiApi::class)
            fun main() {
                ComposeViewport {
                    BasicText("ComposePWA test web app")
                }
            }

            """.trimIndent()
    }
}
