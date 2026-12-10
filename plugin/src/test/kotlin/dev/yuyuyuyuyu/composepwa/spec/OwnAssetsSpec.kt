package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OwnAssetsSpec {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should not touch the project's own PWA assets`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.write(relativePath = "src/webMain/resources/manifest.json", content = "{ \"name\": \"own manifest\" }\n")
        webApp.write(
            relativePath = "src/webMain/resources/registerServiceWorker.js",
            content = "// own service worker registration\n",
        )
        webApp.write(relativePath = "src/webMain/resources/icons/own-icon.png", content = "own icon\n")

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        val resources = webApp.resourcesDir(sourceSetName = "webMain")
        assertContains(charSequence = resources.resolve("manifest.json").readText(), other = "own manifest")
        assertContains(
            charSequence = resources.resolve("registerServiceWorker.js").readText(),
            other = "own service worker registration",
        )
        assertTrue(actual = resources.resolve("icons/own-icon.png").isFile)
        assertFalse(actual = resources.resolve("icons/icon-192x192.png").exists())
    }
}
