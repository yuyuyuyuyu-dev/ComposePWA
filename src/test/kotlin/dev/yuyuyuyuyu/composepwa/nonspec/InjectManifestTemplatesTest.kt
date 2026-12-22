package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import dev.yuyuyuyuyu.composepwa.spec.support.readBundledFile
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InjectManifestTemplatesTest {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should build the service worker of {0} from the bundled templates")
    @CsvSource(
        "wasmJsBrowserDistribution, build/dist/wasmJs/productionExecutable",
        "jsBrowserDistribution, build/dist/js/productionExecutable",
        "composeCompatibilityBrowserDistribution, build/dist/composeWebCompatibility/productionExecutable",
    )
    fun `should build the service worker from the bundled templates`(
        taskName: String,
        outputDirPath: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.runTasks(taskName)

        // Assert
        assertEquals(
            expected = readBundledFile(fileName = "base-service-worker.js"),
            actual = projectDir.resolve("compose-pwa/base-service-worker.js").readText(),
        )
        assertEquals(
            expected = readBundledFile(fileName = "workbox-inject-manifest-config.cjs"),
            actual = projectDir.resolve("compose-pwa/workbox-inject-manifest-config.cjs").readText(),
        )
        assertFalse(
            actual = projectDir.resolve("compose-pwa/workbox-config.cjs").exists(),
            message = "the generateSW config was created in injectManifest mode",
        )
        val builtServiceWorker = projectDir.resolve(outputDirPath).resolve("service-worker.js").readText()
        assertContains(charSequence = builtServiceWorker, other = "workbox.precaching.precacheAndRoute(")
        assertFalse(
            actual = builtServiceWorker.contains("self.__WB_MANIFEST"),
            message = "the precache list was not injected",
        )
        assertContains(charSequence = builtServiceWorker, other = """"url":"index.html"""")
    }

    @ParameterizedTest(name = "should serve the Workbox libraries locally for {0} without precaching them")
    @CsvSource(
        "wasmJsBrowserDistribution, build/dist/wasmJs/productionExecutable",
        "jsBrowserDistribution, build/dist/js/productionExecutable",
        "composeCompatibilityBrowserDistribution, build/dist/composeWebCompatibility/productionExecutable",
    )
    fun `should serve the Workbox libraries locally without precaching them`(
        taskName: String,
        outputDirPath: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks(taskName)

        // Act
        webApp.runTasks(taskName)

        // Assert
        val dist = projectDir.resolve(outputDirPath)
        listOf("workbox-sw", "workbox-core.prod", "workbox-precaching.prod").forEach { module ->
            assertTrue(actual = dist.resolve("workbox/$module.js").isFile, message = "workbox/$module.js")
        }
        val serviceWorker = dist.resolve("service-worker.js").readText()
        assertFalse(
            actual = serviceWorker.contains(""""url":"workbox/"""),
            message = "the Workbox libraries are in the precache list",
        )
        assertFalse(
            actual = serviceWorker.contains("storage.googleapis.com"),
            message = "the service worker loads Workbox from the CDN",
        )
    }
}
