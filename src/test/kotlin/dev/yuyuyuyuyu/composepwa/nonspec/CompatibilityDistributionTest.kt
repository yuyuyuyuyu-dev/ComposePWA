package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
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
        webApp.runTasks("composeCompatibilityBrowserDistribution")

        // Assert
        val serviceWorker =
            projectDir.resolve("build/dist/composeWebCompatibility/productionExecutable").resolve("service-worker.js")
        assertTrue(actual = projectDir.resolve("compose-pwa/workbox-config.cjs").isFile)
        assertTrue(actual = serviceWorker.isFile)
        listOf("originWasmWeb-app.js", "originJsWeb-app.js").forEach { app ->
            assertContains(charSequence = serviceWorker.readText(), other = "\"$app\"")
        }
    }

    @Test
    fun `should build nothing for the compatibility distribution of a Wasm-only app`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.removeJsTarget()
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        val result = webApp.runTasks("composeCompatibilityBrowserDistribution")

        // Assert
        assertEquals(
            expected = TaskOutcome.SKIPPED,
            actual = result.task(":${"composeCompatibilityBrowserDistribution"}")?.outcome,
        )
        assertFalse(actual = projectDir.resolve("build/dist/composeWebCompatibility").exists())
    }
}
