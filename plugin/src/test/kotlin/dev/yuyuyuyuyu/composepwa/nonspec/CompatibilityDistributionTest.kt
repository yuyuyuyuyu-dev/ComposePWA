package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.BrowserDistribution
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CompatibilityDistributionTest {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should precache both apps in the compatibility distribution`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.build(BrowserDistribution.Compatibility.taskName)

        // Assert
        val serviceWorker =
            webApp.distributionDir(distribution = BrowserDistribution.Compatibility).resolve("serviceWorker.js")
        assertTrue(projectDir.resolve("workbox-config.cjs").isFile)
        assertTrue(serviceWorker.isFile)
        listOf("originWasmWeb-app.js", "originJsWeb-app.js").forEach { app ->
            assertContains(serviceWorker.readText(), "\"$app\"")
        }
    }

    @Test
    fun `should build nothing for the compatibility distribution of a Wasm-only app`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir, hasJsTarget = false)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        val result = webApp.build(BrowserDistribution.Compatibility.taskName)

        // Assert
        assertEquals(TaskOutcome.SKIPPED, result.task(":${BrowserDistribution.Compatibility.taskName}")?.outcome)
        assertFalse(projectDir.resolve("build/dist/${BrowserDistribution.Compatibility.directoryName}").exists())
    }
}
