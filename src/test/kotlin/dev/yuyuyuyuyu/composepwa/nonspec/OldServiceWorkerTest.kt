package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecChromium
import dev.yuyuyuyuyu.composepwa.spec.support.DistributionServer
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OldServiceWorkerTest {
    @field:TempDir
    lateinit var projectDir: File

    private val dist: File get() = projectDir.resolve("build/dist/wasmJs/productionExecutable")

    @ParameterizedTest(name = "should update an app built with v0.7.0 (keeps the old registration script: {0})")
    @ValueSource(booleans = [true, false])
    fun `should update an app built with an old version`(keepsOldRegistrationScript: Boolean) {
        // Arrange
        val currentPlugin = """composepwa") version "${System.getProperty("composePwa.version")}""""
        val oldPlugin = """composepwa") version "0.7.0""""
        val registrationScriptPath = "src/webMain/resources/registerServiceWorker.js"
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.replaceText(relativePath = "build.gradle.kts", oldText = currentPlugin, newText = oldPlugin)
        webApp.runTasks("wasmJsBrowserDistribution")
        assertFalse(actual = dist.resolve("service-worker.js").exists())
        DistributionServer(rootDir = dist).use { server ->
            NonSpecChromium.open().use { chromium ->
                chromium.visit(url = server.url)
                chromium.waitForServiceWorkerToControlPage()
                webApp.replaceText(relativePath = "build.gradle.kts", oldText = oldPlugin, newText = currentPlugin)
                webApp.replaceText(
                    relativePath = "src/webMain/resources/index.html",
                    oldText = "<title>ComposePWA test web app</title>",
                    newText = "<title>Updated web app</title>",
                )
                projectDir.resolve("workbox-config-for-wasm.js").delete()
                if (!keepsOldRegistrationScript) projectDir.resolve(registrationScriptPath).delete()
                webApp.runTasks("clean")
                webApp.runTasks("wasmJsBrowserDistribution")

                // Act
                chromium.reloadUntilTitleIs(title = "Updated web app")

                // Assert
                assertEquals(expected = "Updated web app", actual = chromium.title())
                chromium.waitForServiceWorkerToControlPage()
                chromium.goOffline()
                chromium.reload()
                assertEquals(expected = "Updated web app", actual = chromium.title())
                assertTrue(actual = chromium.hasStartedApp(), message = "the updated app did not start offline")
                assertEquals(expected = emptyList(), actual = chromium.errorsOnPage)
            }
        }
    }

    @Test
    fun `should build the same service worker on a second build`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")
        val firstServiceWorker = dist.resolve("service-worker.js").readText()

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        assertEquals(expected = firstServiceWorker, actual = dist.resolve("service-worker.js").readText())
        assertTrue(actual = dist.resolve("serviceWorker.js").isFile)
    }
}
