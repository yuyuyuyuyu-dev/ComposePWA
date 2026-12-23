package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class OwnAssetsSpec {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should not touch the project's own PWA assets`() {
        // Arrange
        val ownManifest = """{ "name": "own manifest" }"""
        val ownServiceWorkerRegistration = "// own service worker registration\n"
        val ownIcon = "own icon\n"
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.write(relativePath = "src/webMain/resources/manifest.json", content = ownManifest)
        webApp.write(
            relativePath = "src/webMain/resources/register-service-worker.js",
            content = ownServiceWorkerRegistration,
        )
        webApp.write(relativePath = "src/webMain/resources/icons/own-icon.png", content = ownIcon)

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        val resources = webApp.resourcesDir(sourceSetName = "webMain")
        assertEquals(expected = ownManifest, actual = resources.resolve("manifest.json").readText())
        assertEquals(
            expected = ownServiceWorkerRegistration,
            actual = resources.resolve("register-service-worker.js").readText(),
        )
        assertEquals(expected = ownIcon, actual = resources.resolve("icons/own-icon.png").readText())
        assertFalse(actual = resources.resolve("icons/icon-192x192.png").exists())
    }
}
