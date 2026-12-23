package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.Chromium
import dev.yuyuyuyuyu.composepwa.spec.support.DistributionServer
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CustomizationSpec {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should build the PWA as customized in the files the plugin created`() {
        // Arrange
        val customizedIcon = "customized icon\n"
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")
        webApp.replaceText(
            relativePath = "src/webMain/resources/manifest.json",
            oldText = """"name": "Compose Multiplatform PWA"""",
            newText = """"name": "Customized PWA"""",
        )
        webApp.replaceText(
            relativePath = "src/webMain/resources/registerServiceWorker.js",
            oldText = """.register("service-worker.js")""",
            newText = """.register("service-worker.js", { updateViaCache: "none" })""",
        )
        webApp.write(relativePath = "src/webMain/resources/icons/icon-192x192.png", content = customizedIcon)
        webApp.replaceText(
            relativePath = "compose-pwa/workbox-config.cjs",
            oldText = "skipWaiting: true,",
            newText =
                """
                cacheId: "customized-pwa",
                skipWaiting: true,
                """.trimIndent(),
        )

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        DistributionServer(rootDir = projectDir.resolve("build/dist/wasmJs/productionExecutable")).use { server ->
            Chromium.open().use { chromium ->
                chromium.visit(url = server.url)
                chromium.waitForServiceWorkerToControlPage()
                assertEquals(expected = "Customized PWA", actual = chromium.manifestName())
                assertEquals(expected = "none", actual = chromium.serviceWorkerUpdateViaCache())
                assertContentEquals(
                    expected = customizedIcon.toByteArray(),
                    actual = chromium.download(relativeUrl = "icons/icon-192x192.png"),
                )
                assertTrue(
                    actual = chromium.cacheNames().any { it.startsWith("customized-pwa-") },
                    message = "the service worker does not use the customized cache ID",
                )
            }
        }
    }

    @Test
    fun `should build the service worker as customized in its template in injectManifest mode`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")
        webApp.replaceText(
            relativePath = "compose-pwa/base-service-worker.js",
            oldText = """workbox.setConfig({ modulePathPrefix: "workbox/" });""",
            newText =
                """
                workbox.setConfig({ modulePathPrefix: "workbox/" });
                workbox.core.setCacheNameDetails({ prefix: "customized-pwa" });
                """.trimIndent(),
        )

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        DistributionServer(rootDir = projectDir.resolve("build/dist/wasmJs/productionExecutable")).use { server ->
            Chromium.open().use { chromium ->
                chromium.visit(url = server.url)
                chromium.waitForServiceWorkerToControlPage()
                assertTrue(
                    actual = chromium.cacheNames().any { it.startsWith("customized-pwa-") },
                    message = "the service worker does not use the customized cache name prefix",
                )
            }
        }
    }
}
