package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.BrowserDistribution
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
        webApp.build(BrowserDistribution.Wasm.taskName)

        // Assert
        val wasmJsMainResources = webApp.resourcesDir(sourceSetName = "wasmJsMain")
        val dist = webApp.distributionDir(distribution = BrowserDistribution.Wasm)
        assertTrue(wasmJsMainResources.resolve("registerServiceWorker.js").isFile)
        assertContains(
            webApp.resourcesDir(sourceSetName = "webMain").resolve("manifest.json").readText(),
            "own manifest in webMain",
        )
        assertFalse(wasmJsMainResources.resolve("manifest.json").exists())
        assertFalse(wasmJsMainResources.resolve("icons").exists())
        assertContains(dist.resolve("manifest.json").readText(), "own manifest in webMain")
        assertContains(dist.resolve("icons/own-icon.png").readText(), "own icon in commonMain")
        assertTrue(dist.resolve("registerServiceWorker.js").isFile)
        assertTrue(dist.resolve("serviceWorker.js").isFile)
    }
}
