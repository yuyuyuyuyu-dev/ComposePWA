package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpreadAssetsSpec {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should work even if PWA assets are scattered across source sets`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "wasmJsMain")
        webApp.write(
            relativePath = "src/webMain/resources/manifest.json",
            content = "{ \"name\": \"own manifest in webMain\" }\n",
        )
        webApp.write(relativePath = "src/commonMain/resources/icons/own-icon.png", content = "own icon in commonMain\n")

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        val wasmJsMainResources = webApp.resourcesDir(sourceSetName = "wasmJsMain")
        val dist = projectDir.resolve("build/dist/wasmJs/productionExecutable")
        assertTrue(actual = wasmJsMainResources.resolve("registerServiceWorker.js").isFile)
        assertContains(
            charSequence = webApp.resourcesDir(sourceSetName = "webMain").resolve("manifest.json").readText(),
            other = "own manifest in webMain",
        )
        assertFalse(actual = wasmJsMainResources.resolve("manifest.json").exists())
        assertFalse(actual = wasmJsMainResources.resolve("icons").exists())
        assertContains(charSequence = dist.resolve("manifest.json").readText(), other = "own manifest in webMain")
        assertContains(charSequence = dist.resolve("icons/own-icon.png").readText(), other = "own icon in commonMain")
        assertTrue(actual = dist.resolve("registerServiceWorker.js").isFile)
        assertTrue(actual = dist.resolve("serviceWorker.js").isFile)
    }
}
