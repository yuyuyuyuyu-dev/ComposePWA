package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.BrowserDistribution
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PerTargetPageSpec {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should build each per-target page as a PWA`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "wasmJsMain")
        webApp.writeIndexHtml(sourceSetName = "jsMain")

        // Act
        webApp.build(BrowserDistribution.Wasm.taskName, BrowserDistribution.Js.taskName)

        // Assert
        listOf(BrowserDistribution.Wasm, BrowserDistribution.Js).forEach { distribution ->
            assertTrue(
                webApp.distributionDir(distribution = distribution).resolve("serviceWorker.js").isFile,
                "serviceWorker.js for ${distribution.directoryName}",
            )
        }
        listOf("wasmJsMain", "jsMain").forEach { sourceSetName ->
            val resources = webApp.resourcesDir(sourceSetName = sourceSetName)
            assertTrue(resources.resolve("manifest.json").isFile, "manifest.json in $sourceSetName")
            assertTrue(
                resources.resolve("registerServiceWorker.js").isFile,
                "registerServiceWorker.js in $sourceSetName",
            )
            assertTrue(resources.resolve("icons/icon-192x192.png").isFile, "icons in $sourceSetName")
            val indexHtml = resources.resolve("index.html").readText()
            assertContains(indexHtml, "registerServiceWorker.js")
            assertContains(indexHtml, "manifest.json")
        }
        listOf("webMain", "commonMain").forEach { sourceSetName ->
            assertFalse(
                webApp.resourcesDir(sourceSetName = sourceSetName).exists(),
                "files were generated into $sourceSetName",
            )
        }
    }
}
