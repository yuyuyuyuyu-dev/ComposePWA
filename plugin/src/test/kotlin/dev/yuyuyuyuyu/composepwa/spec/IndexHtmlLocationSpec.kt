package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IndexHtmlLocationSpec {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should put the PWA files next to index.html in {0}")
    @CsvSource(
        "webMain, wasmJsBrowserDistribution, build/dist/wasmJs/productionExecutable",
        "wasmJsMain, wasmJsBrowserDistribution, build/dist/wasmJs/productionExecutable",
        "jsMain, jsBrowserDistribution, build/dist/js/productionExecutable",
        "commonMain, wasmJsBrowserDistribution, build/dist/wasmJs/productionExecutable",
    )
    fun `should put the PWA files next to index html`(
        sourceSetName: String,
        taskName: String,
        outputDirPath: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = sourceSetName)

        // Act
        webApp.runTasks(taskName)

        // Assert
        val resources = webApp.resourcesDir(sourceSetName = sourceSetName)
        assertTrue(projectDir.resolve(outputDirPath).resolve("serviceWorker.js").isFile)
        assertTrue(resources.resolve("manifest.json").isFile)
        assertTrue(resources.resolve("registerServiceWorker.js").isFile)
        assertTrue(resources.resolve("icons/icon-192x192.png").isFile)
        val indexHtml = resources.resolve("index.html").readText()
        assertContains(indexHtml, "registerServiceWorker.js")
        assertContains(indexHtml, "manifest.json")
        listOf("webMain", "wasmJsMain", "jsMain", "commonMain").minus(sourceSetName).forEach { otherSourceSetName ->
            assertFalse(
                webApp.resourcesDir(sourceSetName = otherSourceSetName).exists(),
                "files were generated into $otherSourceSetName",
            )
        }
    }
}
