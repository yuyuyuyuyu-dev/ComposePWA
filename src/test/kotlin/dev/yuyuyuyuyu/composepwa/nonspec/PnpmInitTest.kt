package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PnpmInitTest {
    @field:TempDir
    lateinit var projectDir: File

    private fun runPnpmInit() {
        val process =
            ProcessBuilder("npx", "--yes", "pnpm@latest", "init")
                .directory(projectDir)
                .redirectErrorStream(true)
                .start()
        val output = process.inputStream.bufferedReader().readText()
        assertEquals(expected = 0, actual = process.waitFor(), message = "pnpm init failed:\n$output")
    }

    private fun assertPnpmInitWroteTheFieldsThisTestIsAbout() {
        val packageJsonText = projectDir.resolve("package.json").readText()
        val packageJson = Json.parseToJsonElement(packageJsonText).jsonObject
        assertEquals(
            expected = "module",
            actual = packageJson["type"]?.jsonPrimitive?.content,
            message = packageJsonText,
        )
        assertEquals(
            expected = "pnpm",
            actual =
                packageJson["devEngines"]
                    ?.jsonObject
                    ?.get("packageManager")
                    ?.jsonObject
                    ?.get("name")
                    ?.jsonPrimitive
                    ?.content,
            message = packageJsonText,
        )
        assertTrue(
            actual =
                packageJson["packageManager"]
                    ?.jsonPrimitive
                    ?.content
                    .orEmpty()
                    .startsWith("pnpm@"),
            message = packageJsonText,
        )
    }

    private fun assertBothServiceWorkersWereGenerated() {
        listOf(
            "build/dist/wasmJs/productionExecutable",
            "build/dist/js/productionExecutable",
        ).forEach { outputDirPath ->
            assertTrue(
                actual = projectDir.resolve(outputDirPath).resolve("service-worker.js").isFile,
                message = "service-worker.js in $outputDirPath",
            )
        }
    }

    @Test
    fun `should build after pnpm init with kotlin js yarn turned off`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        runPnpmInit()
        assertPnpmInitWroteTheFieldsThisTestIsAbout()
        webApp.append(relativePath = "gradle.properties", content = "kotlin.js.yarn=false\n")

        // Act
        webApp.runTasks("wasmJsBrowserDistribution", "jsBrowserDistribution")

        // Assert
        assertBothServiceWorkersWereGenerated()
    }

    @Test
    fun `should build after pnpm init with the Yarn Corepack check skipped`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        runPnpmInit()
        assertPnpmInitWroteTheFieldsThisTestIsAbout()

        // Act
        webApp.runTasks(
            "wasmJsBrowserDistribution",
            "jsBrowserDistribution",
            extraEnvironment = mapOf("SKIP_YARN_COREPACK_CHECK" to "1"),
        )

        // Assert
        assertBothServiceWorkersWereGenerated()
    }
}
