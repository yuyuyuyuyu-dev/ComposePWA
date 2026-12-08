package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.BrowserDistribution
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.io.File
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InjectManifestSpec {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should build {0} as a PWA with injectManifest")
    @EnumSource(names = ["Wasm", "Js"])
    fun `should build each target as a PWA with injectManifest`(distribution: BrowserDistribution) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.build(distribution.taskName)

        // Assert
        val serviceWorker = webApp.distributionDir(distribution = distribution).resolve("serviceWorker.js")
        assertTrue(projectDir.resolve("serviceWorker.js").isFile)
        assertTrue(projectDir.resolve("workbox-inject-manifest-config.cjs").isFile)
        assertTrue(serviceWorker.isFile)
        val builtServiceWorker = serviceWorker.readText()
        assertFalse(builtServiceWorker.contains("self.__WB_MANIFEST"), "the precache list was not injected")
        assertContains(builtServiceWorker, "\"url\":\"index.html\"")
    }
}
