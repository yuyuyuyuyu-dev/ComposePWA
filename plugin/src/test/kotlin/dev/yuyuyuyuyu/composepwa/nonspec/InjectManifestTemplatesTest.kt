package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.BrowserDistribution
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import dev.yuyuyuyuyu.composepwa.spec.support.readBundledFile
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.io.File
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InjectManifestTemplatesTest {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should build the {0} service worker from the bundled templates")
    @EnumSource
    fun `should build the service worker from the bundled templates`(distribution: BrowserDistribution) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.build(distribution.taskName)

        // Assert
        assertEquals(readBundledFile(fileName = "serviceWorker.js"), projectDir.resolve("serviceWorker.js").readText())
        assertEquals(
            readBundledFile(fileName = "workbox-inject-manifest-config.cjs"),
            projectDir.resolve("workbox-inject-manifest-config.cjs").readText(),
        )
        assertFalse(
            projectDir.resolve("workbox-config.cjs").exists(),
            "the generateSW config was created in injectManifest mode",
        )
        assertContains(
            webApp.distributionDir(distribution = distribution).resolve("serviceWorker.js").readText(),
            "workbox.precaching.precacheAndRoute(",
        )
    }

    @ParameterizedTest(name = "should serve the Workbox libraries locally for {0} without precaching them")
    @EnumSource
    fun `should serve the Workbox libraries locally without precaching them`(distribution: BrowserDistribution) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.build(distribution.taskName)

        // Act
        webApp.build(distribution.taskName)

        // Assert
        val dist = webApp.distributionDir(distribution = distribution)
        listOf("workbox-sw", "workbox-core.prod", "workbox-precaching.prod").forEach { module ->
            assertTrue(dist.resolve("workbox/$module.js").isFile, "workbox/$module.js")
        }
        val serviceWorker = dist.resolve("serviceWorker.js").readText()
        assertFalse(serviceWorker.contains("\"url\":\"workbox/"), "the Workbox libraries are in the precache list")
        assertFalse(serviceWorker.contains("storage.googleapis.com"), "the service worker loads Workbox from the CDN")
    }
}
