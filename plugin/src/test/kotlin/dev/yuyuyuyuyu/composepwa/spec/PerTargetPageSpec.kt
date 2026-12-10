package dev.yuyuyuyuyu.composepwa.spec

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
        webApp.runTasks("wasmJsBrowserDistribution", "jsBrowserDistribution")

        // Assert
        listOf(
            "build/dist/wasmJs/productionExecutable",
            "build/dist/js/productionExecutable",
        ).forEach { outputDirPath ->
            assertTrue(
                actual = projectDir.resolve(outputDirPath).resolve("serviceWorker.js").isFile,
                message = "serviceWorker.js in $outputDirPath",
            )
        }
        listOf("wasmJsMain", "jsMain").forEach { sourceSetName ->
            val resources = webApp.resourcesDir(sourceSetName = sourceSetName)
            assertTrue(actual = resources.resolve("manifest.json").isFile, message = "manifest.json in $sourceSetName")
            assertTrue(
                actual = resources.resolve("registerServiceWorker.js").isFile,
                message = "registerServiceWorker.js in $sourceSetName",
            )
            assertTrue(actual = resources.resolve("icons/icon-192x192.png").isFile, message = "icons in $sourceSetName")
            val indexHtml = resources.resolve("index.html").readText()
            assertContains(charSequence = indexHtml, other = "registerServiceWorker.js")
            assertContains(charSequence = indexHtml, other = "manifest.json")
        }
        listOf("webMain", "commonMain").forEach { sourceSetName ->
            assertFalse(
                actual = webApp.resourcesDir(sourceSetName = sourceSetName).exists(),
                message = "files were generated into $sourceSetName",
            )
        }
    }
}
