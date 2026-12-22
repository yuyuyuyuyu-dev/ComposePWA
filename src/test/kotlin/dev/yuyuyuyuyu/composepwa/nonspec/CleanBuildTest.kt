package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CleanBuildTest {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should build the PWA when clean and {0} run in one command")
    @CsvSource(
        "wasmJsBrowserDistribution, buildWasmAsPwa",
        "jsBrowserDistribution, buildJsAsPwa",
        "composeCompatibilityBrowserDistribution, buildCompatibilityAsPwa",
    )
    fun `should build the PWA when clean and the distribution task run in one command`(
        distributionTaskName: String,
        buildAsPwaTaskName: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        val result = webApp.runTasks("clean", distributionTaskName)

        // Assert
        assertEquals(expected = TaskOutcome.SUCCESS, actual = result.task(":$buildAsPwaTaskName")?.outcome)
    }

    @Test
    fun `should create the Workbox config again after it is deleted`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")
        val workboxConfigFile = projectDir.resolve("compose-pwa/workbox-config.cjs")
        assertTrue(actual = workboxConfigFile.delete())

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        assertTrue(actual = workboxConfigFile.isFile)
    }
}
