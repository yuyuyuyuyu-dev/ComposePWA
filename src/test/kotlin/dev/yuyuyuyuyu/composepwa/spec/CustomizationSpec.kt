package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.Chromium
import dev.yuyuyuyuyu.composepwa.spec.support.DistributionServer
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import dev.yuyuyuyuyu.composepwa.spec.support.readBundledIcon
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
            relativePath = "src/webMain/resources/register-service-worker.js",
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
    fun `should let users edit the tags in index html`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")
        webApp.write(relativePath = "src/webMain/resources/own-manifest.json", content = """{ "name": "Own PWA" }""")
        webApp.write(
            relativePath = "src/webMain/resources/own-registration.js",
            content = """navigator.serviceWorker.register("service-worker.js", { updateViaCache: "none" });""",
        )
        webApp.replaceText(
            relativePath = "src/webMain/resources/index.html",
            oldText = """<link rel="manifest" href="manifest.json">""",
            newText = """<link rel="manifest" href="own-manifest.json">""",
        )
        webApp.replaceText(
            relativePath = "src/webMain/resources/index.html",
            oldText = """<script type="application/javascript" src="register-service-worker.js"></script>""",
            newText = """<script defer src="own-registration.js"></script>""",
        )
        val editedIndexHtml = webApp.resourcesDir(sourceSetName = "webMain").resolve("index.html").readText()

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        DistributionServer(rootDir = projectDir.resolve("build/dist/wasmJs/productionExecutable")).use { server ->
            Chromium.open().use { chromium ->
                chromium.visit(url = server.url)
                chromium.waitForServiceWorkerToControlPage()
                assertEquals(
                    expected = editedIndexHtml,
                    actual = chromium.download(relativeUrl = "index.html").decodeToString(),
                )
                assertEquals(expected = "Own PWA", actual = chromium.manifestName())
                assertEquals(expected = "none", actual = chromium.serviceWorkerUpdateViaCache())
            }
        }
    }

    @Test
    fun `should let users start over after customizing the PWA`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        val resources = webApp.resourcesDir(sourceSetName = "webMain")
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")
        val defaultIndexHtml = resources.resolve("index.html").readText()
        webApp.write(relativePath = "src/webMain/resources/manifest.json", content = """{ "name": "Customized PWA" }""")
        webApp.write(
            relativePath = "src/webMain/resources/register-service-worker.js",
            content = """navigator.serviceWorker.register("service-worker.js", { updateViaCache: "none" });""",
        )
        webApp.write(relativePath = "src/webMain/resources/icons/icon-192x192.png", content = "customized icon\n")
        webApp.replaceText(
            relativePath = "compose-pwa/workbox-config.cjs",
            oldText = "skipWaiting: true,",
            newText =
                """
                cacheId: "customized-pwa",
                skipWaiting: true,
                """.trimIndent(),
        )
        webApp.runTasks("wasmJsBrowserDistribution")
        listOf(
            projectDir.resolve("compose-pwa"),
            resources.resolve("manifest.json"),
            resources.resolve("register-service-worker.js"),
            resources.resolve("icons"),
        ).forEach { customizedFile -> assertTrue(actual = customizedFile.deleteRecursively()) }
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        DistributionServer(rootDir = projectDir.resolve("build/dist/wasmJs/productionExecutable")).use { server ->
            Chromium.open().use { chromium ->
                chromium.visit(url = server.url)
                chromium.waitForServiceWorkerToControlPage()
                assertEquals(
                    expected = defaultIndexHtml,
                    actual = chromium.download(relativeUrl = "index.html").decodeToString(),
                )
                assertEquals(expected = "Compose Multiplatform PWA", actual = chromium.manifestName())
                assertEquals(expected = "imports", actual = chromium.serviceWorkerUpdateViaCache())
                assertContentEquals(
                    expected = readBundledIcon(relativePath = "icons/icon-192x192.png"),
                    actual = chromium.download(relativeUrl = "icons/icon-192x192.png"),
                )
                assertFalse(
                    actual = chromium.cacheNames().any { it.startsWith("customized-pwa-") },
                    message = "the service worker still uses the customized cache ID",
                )
            }
        }
    }

    @Test
    fun `should build the service worker as customized in the files the plugin created in injectManifest mode`() {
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
        webApp.write(relativePath = "src/webMain/resources/notes.txt", content = "notes\n")
        webApp.replaceText(
            relativePath = "compose-pwa/workbox-inject-manifest-config.cjs",
            oldText = """"**/*.{html,""",
            newText = """"**/*.{txt,html,""",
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
                assertTrue(
                    actual = chromium.hasCached(relativeUrl = "notes.txt"),
                    message = "the service worker does not cache the file type added in the Workbox config",
                )
            }
        }
    }
}
