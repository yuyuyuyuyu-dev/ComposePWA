package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PwaBuildSpec {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should build {0} as a PWA")
    @CsvSource(
        "Wasm, wasmJsBrowserDistribution, build/dist/wasmJs/productionExecutable",
        "Js, jsBrowserDistribution, build/dist/js/productionExecutable",
    )
    fun `should build each target as a PWA`(
        targetName: String,
        taskName: String,
        outputDirPath: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.runTasks(taskName)

        // Assert
        val resources = webApp.resourcesDir(sourceSetName = "webMain")
        val dist = projectDir.resolve(outputDirPath)
        assertTrue(dist.resolve("serviceWorker.js").isFile, "no service worker was built for $targetName")
        assertTrue(projectDir.resolve("workbox-config.cjs").isFile)
        assertTrue(resources.resolve("manifest.json").isFile)
        assertTrue(resources.resolve("registerServiceWorker.js").isFile)
        listOf("72x72", "96x96", "128x128", "144x144", "152x152", "192x192", "384x384", "512x512").forEach { size ->
            assertTrue(resources.resolve("icons/icon-$size.png").isFile, "icons/icon-$size.png")
        }
        val indexHtml = resources.resolve("index.html").readText()
        assertContains(indexHtml, "registerServiceWorker.js")
        assertContains(indexHtml, "manifest.json")
        assertFalse(resources.resolve("__MACOSX").exists())
        assertFalse(resources.resolve("icons/.DS_Store").exists())
        assertFalse(dist.resolve("__MACOSX").exists())
    }
}
