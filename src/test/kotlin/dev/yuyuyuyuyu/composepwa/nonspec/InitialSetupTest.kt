package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
import dev.yuyuyuyuyu.composepwa.spec.support.INDEX_HTML
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InitialSetupTest {
    @field:TempDir
    lateinit var projectDir: File

    private val scriptTag = """<script type="application/javascript" src="registerServiceWorker.js"></script>"""
    private val manifestTag = """<link rel="manifest" href="manifest.json">"""

    @Test
    fun `should not add the tags or the assets again after they are removed`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")
        val resources = webApp.resourcesDir(sourceSetName = "webMain")
        webApp.writeIndexHtml(sourceSetName = "webMain")
        assertTrue(actual = resources.resolve("registerServiceWorker.js").delete())
        assertTrue(actual = resources.resolve("manifest.json").delete())
        assertTrue(actual = resources.resolve("icons").deleteRecursively())

        // Act
        webApp.runTasks("wasmJsBrowserDistribution", "jsBrowserDistribution")

        // Assert
        assertEquals(expected = INDEX_HTML, actual = resources.resolve("index.html").readText())
        assertEquals(expected = listOf("index.html"), actual = resources.list()?.toList())
    }

    @Test
    fun `should not add the default files next to renamed ones`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")
        val resources = webApp.resourcesDir(sourceSetName = "webMain")
        val renamedFileNames =
            mapOf("registerServiceWorker.js" to "register.js", "manifest.json" to "app.webmanifest")
        renamedFileNames.forEach { (defaultFileName, newFileName) ->
            assertTrue(actual = resources.resolve(defaultFileName).renameTo(resources.resolve(newFileName)))
            webApp.replaceText(
                relativePath = "src/webMain/resources/index.html",
                oldText = defaultFileName,
                newText = newFileName,
            )
        }
        val indexHtmlWithNewNames = resources.resolve("index.html").readText()

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        assertEquals(expected = indexHtmlWithNewNames, actual = resources.resolve("index.html").readText())
        renamedFileNames.keys.forEach { defaultFileName ->
            assertFalse(actual = resources.resolve(defaultFileName).exists(), message = defaultFileName)
        }
    }

    @Test
    fun `should create deleted assets again while index html still loads them`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")
        val resources = webApp.resourcesDir(sourceSetName = "webMain")
        assertTrue(actual = resources.resolve("registerServiceWorker.js").delete())
        assertTrue(actual = resources.resolve("manifest.json").delete())
        assertTrue(actual = resources.resolve("icons").deleteRecursively())

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        listOf("registerServiceWorker.js", "manifest.json", "icons/icon-192x192.png").forEach { relativePath ->
            assertTrue(actual = resources.resolve(relativePath).isFile, message = relativePath)
        }
    }

    @Test
    fun `should set up the index html of every target on the first build of one target`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "wasmJsMain")
        webApp.writeIndexHtml(sourceSetName = "jsMain")

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        listOf("wasmJsMain", "jsMain").forEach { sourceSetName ->
            val resources = webApp.resourcesDir(sourceSetName = sourceSetName)
            val indexHtml = resources.resolve("index.html").readText()
            assertContains(charSequence = indexHtml, other = scriptTag)
            assertContains(charSequence = indexHtml, other = manifestTag)
            listOf("registerServiceWorker.js", "manifest.json", "icons/icon-192x192.png").forEach { relativePath ->
                assertTrue(
                    actual = resources.resolve(relativePath).isFile,
                    message = "$relativePath in $sourceSetName",
                )
            }
        }
    }

    @Test
    fun `should not create files for a target the project does not have`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.removeJsTarget()
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.write(
            relativePath = "src/wasmJsMain/resources/manifest.json",
            content = """{ "name": "own manifest" }""",
        )

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        assertFalse(actual = projectDir.resolve("src/jsMain").exists())
    }

    @Test
    fun `should finish the setup without a distribution build`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsProcessResources")
        assertTrue(actual = projectDir.resolve("compose-pwa/workbox-config.cjs").isFile)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.runTasks("wasmJsProcessResources")

        // Assert
        assertEquals(
            expected = INDEX_HTML,
            actual = webApp.resourcesDir(sourceSetName = "webMain").resolve("index.html").readText(),
        )
    }
}
