package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecChromium
import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
import dev.yuyuyuyuyu.composepwa.spec.support.DistributionServer
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OldServiceWorkerTest {
    @field:TempDir
    lateinit var projectDir: File

    private val dist: File get() = projectDir.resolve("build/dist/wasmJs/productionExecutable")
    private val currentPlugin = """composepwa") version "${System.getProperty("composePwa.version")}""""
    private val oldPlugin = """composepwa") version "0.7.0""""

    @ParameterizedTest(name = "should update an app built with v0.7.0 (edited the registration script: {0})")
    @ValueSource(booleans = [true, false])
    fun `should update an app built with an old version`(editedRegistrationScript: Boolean) {
        // Arrange
        val registeredServiceWorker = if (editedRegistrationScript) "serviceWorker.js" else "service-worker.js"
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.replaceText(relativePath = "build.gradle.kts", oldText = currentPlugin, newText = oldPlugin)
        webApp.runTasks("wasmJsBrowserDistribution")
        assertFalse(actual = dist.resolve("service-worker.js").exists())
        DistributionServer(rootDir = dist).use { server ->
            NonSpecChromium.open().use { chromium ->
                chromium.visit(url = server.url)
                chromium.waitForServiceWorkerToControlPage()
                assertTrue(actual = chromium.hasStartedApp(), message = "the old app did not start")
                webApp.replaceText(
                    relativePath = "src/webMain/resources/index.html",
                    oldText = "<title>ComposePWA test web app</title>",
                    newText = "<title>Updated web app</title>",
                )
                migrateToCurrentPlugin(webApp = webApp, editsRegistrationScript = editedRegistrationScript)
                webApp.runTasks("wasmJsBrowserDistribution")

                // Act
                chromium.reload()
                val hasStartedOldApp = chromium.hasStartedApp()
                chromium.waitForServiceWorkerToBeReplaced()
                val errorsBeforeUpdate = chromium.errorsOnPage
                chromium.reload()

                // Assert
                assertTrue(actual = hasStartedOldApp, message = "the old app did not start during the update")
                assertEquals(expected = emptyList(), actual = errorsBeforeUpdate, message = "errors before updating")
                assertEquals(expected = "Updated web app", actual = chromium.title())
                assertTrue(actual = chromium.hasStartedApp(), message = "the updated app did not start")
                chromium.waitForServiceWorkerToBeActivated(fileName = registeredServiceWorker)
                assertEquals(expected = emptyList(), actual = chromium.errorsOnPage, message = "errors after updating")
                chromium.goOffline()
                chromium.reload()
                assertEquals(expected = "Updated web app", actual = chromium.title())
                assertTrue(actual = chromium.hasStartedApp(), message = "the updated app did not start offline")
                assertEquals(expected = emptyList(), actual = chromium.errorsOnPage, message = "errors offline")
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

    private fun migrateToCurrentPlugin(
        webApp: NonSpecWebApp,
        editsRegistrationScript: Boolean,
    ) {
        val resources = projectDir.resolve("src/webMain/resources")
        val oldRegistrationScript = resources.resolve("registerServiceWorker.js")
        webApp.replaceText(relativePath = "build.gradle.kts", oldText = oldPlugin, newText = currentPlugin)
        projectDir.resolve("workbox-config-for-wasm.js").delete()
        webApp.runTasks("clean")
        assertContains(
            charSequence = webApp.runTasksExpectingFailure("wasmJsBrowserDistribution").output,
            other = "registerServiceWorker.js (identical to the old bundled default; safe to delete)",
        )
        if (editsRegistrationScript) {
            oldRegistrationScript.appendText("""console.log("edited");""")
            assertTrue(actual = oldRegistrationScript.renameTo(resources.resolve("register-service-worker.js")))
            webApp.replaceText(
                relativePath = "src/webMain/resources/index.html",
                oldText = "registerServiceWorker.js",
                newText = "register-service-worker.js",
            )
        } else {
            assertTrue(actual = oldRegistrationScript.delete())
            webApp.replaceText(
                relativePath = "src/webMain/resources/index.html",
                oldText = """<script type="application/javascript" src="registerServiceWorker.js"></script>""",
                newText = "",
            )
        }
    }
}
