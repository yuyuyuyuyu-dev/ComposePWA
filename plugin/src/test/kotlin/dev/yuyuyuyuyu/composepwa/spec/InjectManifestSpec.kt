package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InjectManifestSpec {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should build {0} as a PWA with injectManifest")
    @CsvSource(
        textBlock = """
            Wasm,               wasmJsBrowserDistribution,               build/dist/wasmJs/productionExecutable
            Js,                 jsBrowserDistribution,                   build/dist/js/productionExecutable
            Compatibility mode, composeCompatibilityBrowserDistribution, build/dist/composeWebCompatibility/productionExecutable
""",
    )
    fun `should build each distribution as a PWA with injectManifest`(
        distributionName: String,
        taskName: String,
        outputDirPath: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.runTasks(taskName)

        // Assert
        val serviceWorker = projectDir.resolve(outputDirPath).resolve("serviceWorker.js")
        assertTrue(actual = projectDir.resolve("serviceWorker.js").isFile)
        assertTrue(actual = projectDir.resolve("workbox-inject-manifest-config.cjs").isFile)
        assertTrue(actual = serviceWorker.isFile, message = "no service worker was built for $distributionName")
        val builtServiceWorker = serviceWorker.readText()
        assertFalse(
            actual = builtServiceWorker.contains("self.__WB_MANIFEST"),
            message = "the precache list was not injected",
        )
        assertContains(charSequence = builtServiceWorker, other = "\"url\":\"index.html\"")
    }
}
