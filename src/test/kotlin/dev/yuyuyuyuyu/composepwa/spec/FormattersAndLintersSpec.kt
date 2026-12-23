package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FormattersAndLintersSpec {
    @field:TempDir
    lateinit var projectDir: File

    private val npmToolingDirectory = File(System.getProperty("composePwa.npmToolingDirectory"))

    private fun runTool(
        toolName: String,
        arguments: List<String>,
    ): Result<String> {
        val process =
            ProcessBuilder(listOf(npmToolingDirectory.resolve("node_modules/.bin/$toolName").path) + arguments)
                .directory(projectDir)
                .redirectErrorStream(true)
                .start()
        val output = process.inputStream.bufferedReader().readText()
        return if (process.waitFor() == 0) {
            Result.success(output)
        } else {
            Result.failure(IllegalStateException("$toolName rejected the files:\n$output"))
        }
    }

    private fun projectFiles(): Map<String, String> =
        projectDir
            .walk()
            .onEnter { it.name !in setOf("build", ".gradle", ".kotlin") }
            .filter { it.isFile }
            .associate { it.relativeTo(projectDir).path to it.readText() }

    @Test
    fun `should not fight formatters or linters`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution", "jsBrowserDistribution")
        runTool(
            toolName = "prettier",
            arguments =
                listOf(
                    "--write",
                    "--ignore-path",
                    "/dev/null",
                    "src/webMain/resources/index.html",
                    "src/webMain/resources/manifest.json",
                    "src/webMain/resources/register-service-worker.js",
                    "compose-pwa/workbox-config.cjs",
                ),
        ).getOrThrow()
        val formattedProjectFiles = projectFiles()

        // Act
        webApp.runTasks("wasmJsBrowserDistribution", "jsBrowserDistribution")

        // Assert
        assertEquals(expected = formattedProjectFiles.keys, actual = projectFiles().keys)
        formattedProjectFiles.forEach { (relativePath, formattedContent) ->
            assertEquals(
                expected = formattedContent,
                actual = projectDir.resolve(relativePath).readText(),
                message = "the build rewrote $relativePath",
            )
        }
        val eslintResult =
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
                        "src/webMain/resources/register-service-worker.js",
                        "compose-pwa/workbox-config.cjs",
                    ),
            )
        assertTrue(actual = eslintResult.isSuccess, message = eslintResult.exceptionOrNull()?.message)
        val htmlhintResult = runTool(toolName = "htmlhint", arguments = listOf("src/webMain/resources/index.html"))
        assertTrue(actual = htmlhintResult.isSuccess, message = htmlhintResult.exceptionOrNull()?.message)
    }
}
