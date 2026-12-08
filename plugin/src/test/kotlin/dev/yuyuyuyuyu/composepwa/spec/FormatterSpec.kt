package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.INDEX_HTML_WITH_PWA_TAGS
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class FormatterSpec {
    @field:TempDir
    lateinit var projectDir: File

    private val npmToolingDirectory = File(System.getProperty("composePwa.npmToolingDirectory"))

    private fun runTool(
        toolName: String,
        arguments: List<String>,
    ) {
        val process =
            ProcessBuilder(listOf(npmToolingDirectory.resolve("node_modules/.bin/$toolName").path) + arguments)
                .directory(projectDir)
                .redirectErrorStream(true)
                .start()
        val output = process.inputStream.bufferedReader().readText()
        assertEquals(0, process.waitFor(), "$toolName rejected the generated files:\n$output")
    }

    @Test
    fun `should not fight the formatter`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain", html = INDEX_HTML_WITH_PWA_TAGS)
        val projectFilesBeforeBuild =
            projectDir
                .walk()
                .filter { it.isFile }
                .associate { it.relativeTo(projectDir).path to it.readText() }

        // Act
        webApp.build(
            "initComposePwaForWasm",
            "initComposePwaForJs",
            "initWorkboxConfigForWasm",
            "initWorkboxConfigForJs",
        )

        // Assert
        projectFilesBeforeBuild.forEach { (relativePath, contentBeforeBuild) ->
            assertEquals(
                contentBeforeBuild,
                projectDir.resolve(relativePath).readText(),
                "the plugin rewrote $relativePath",
            )
        }
        runTool(
            toolName = "prettier",
            arguments =
                listOf(
                    "--check",
                    "--ignore-path",
                    "/dev/null",
                    "src/webMain/resources/index.html",
                    "src/webMain/resources/manifest.json",
                    "src/webMain/resources/registerServiceWorker.js",
                    "workbox-config.cjs",
                ),
        )
        runTool(
            toolName = "eslint",
            arguments =
                listOf(
                    "--config",
                    npmToolingDirectory.resolve("eslint.config.mjs").path,
                    "--no-ignore",
                    "--max-warnings",
                    "0",
                    "src/webMain/resources/manifest.json",
                    "src/webMain/resources/registerServiceWorker.js",
                    "workbox-config.cjs",
                ),
        )
        runTool(toolName = "htmlhint", arguments = listOf("src/webMain/resources/index.html"))
    }
}
