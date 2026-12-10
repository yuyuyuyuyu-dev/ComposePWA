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
        textBlock = """
            Wasm,               wasmJsBrowserDistribution,               build/dist/wasmJs/productionExecutable
            Js,                 jsBrowserDistribution,                   build/dist/js/productionExecutable
            Compatibility mode, composeCompatibilityBrowserDistribution, build/dist/composeWebCompatibility/productionExecutable
""",
    )
    fun `should build each distribution as a PWA`(
        distributionName: String,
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
        assertTrue(
            actual = dist.resolve("serviceWorker.js").isFile,
            message = "no service worker was built for $distributionName",
        )
        assertTrue(actual = projectDir.resolve("workbox-config.cjs").isFile)
        assertTrue(actual = resources.resolve("manifest.json").isFile)
        assertTrue(actual = resources.resolve("registerServiceWorker.js").isFile)
        listOf("72x72", "96x96", "128x128", "144x144", "152x152", "192x192", "384x384", "512x512").forEach { size ->
            assertTrue(actual = resources.resolve("icons/icon-$size.png").isFile, message = "icons/icon-$size.png")
        }
        val indexHtml = resources.resolve("index.html").readText()
        assertContains(charSequence = indexHtml, other = "registerServiceWorker.js")
        assertContains(charSequence = indexHtml, other = "manifest.json")
        assertFalse(actual = resources.resolve("__MACOSX").exists())
        assertFalse(actual = resources.resolve("icons/.DS_Store").exists())
        assertFalse(actual = dist.resolve("__MACOSX").exists())
    }
}
