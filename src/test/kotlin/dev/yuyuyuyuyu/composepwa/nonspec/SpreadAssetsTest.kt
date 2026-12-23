package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import dev.yuyuyuyuyu.composepwa.spec.support.readBundledFile
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpreadAssetsTest {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should work even if PWA assets are scattered across source sets`() {
        // Arrange
        val ownManifest = """{ "name": "own manifest in webMain" }"""
        val ownIcon = "own icon in commonMain\n"
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "wasmJsMain")
        webApp.write(relativePath = "src/webMain/resources/manifest.json", content = ownManifest)
        webApp.write(relativePath = "src/commonMain/resources/icons/own-icon.png", content = ownIcon)

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        val wasmJsMainResources = webApp.resourcesDir(sourceSetName = "wasmJsMain")
        val dist = projectDir.resolve("build/dist/wasmJs/productionExecutable")
        assertEquals(
            expected = readBundledFile(fileName = "register-service-worker.js"),
            actual = wasmJsMainResources.resolve("register-service-worker.js").readText(),
        )
        assertEquals(
            expected = ownManifest,
            actual = webApp.resourcesDir(sourceSetName = "webMain").resolve("manifest.json").readText(),
        )
        assertEquals(
            expected = ownIcon,
            actual = webApp.resourcesDir(sourceSetName = "commonMain").resolve("icons/own-icon.png").readText(),
        )
        assertFalse(actual = wasmJsMainResources.resolve("manifest.json").exists())
        assertFalse(actual = wasmJsMainResources.resolve("icons").exists())
        assertEquals(expected = ownManifest, actual = dist.resolve("manifest.json").readText())
        assertEquals(expected = ownIcon, actual = dist.resolve("icons/own-icon.png").readText())
        assertEquals(
            expected = readBundledFile(fileName = "register-service-worker.js"),
            actual = dist.resolve("register-service-worker.js").readText(),
        )
        assertTrue(actual = dist.resolve("service-worker.js").isFile)
    }
}
