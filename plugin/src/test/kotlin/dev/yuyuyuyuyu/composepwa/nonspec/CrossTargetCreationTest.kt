package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CrossTargetCreationTest {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should not break a working build when creating missing PWA assets`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.write(
            relativePath = "src/wasmJsMain/resources/registerServiceWorker.js",
            content = "// wasm-specific service worker registration\n",
        )
        webApp.write(
            relativePath = "src/wasmJsMain/resources/manifest.json",
            content = "{ \"name\": \"wasm-specific manifest\" }\n",
        )
        webApp.write(relativePath = "src/wasmJsMain/resources/icons/icon-192x192.png", content = "wasm-specific icon\n")

        // Act
        webApp.runTasks("wasmJsBrowserDistribution", "jsBrowserDistribution")

        // Assert
        val jsMainResources = webApp.resourcesDir(sourceSetName = "jsMain")
        val webMainResources = webApp.resourcesDir(sourceSetName = "webMain")
        assertTrue(jsMainResources.resolve("registerServiceWorker.js").isFile)
        assertTrue(jsMainResources.resolve("manifest.json").isFile)
        assertTrue(jsMainResources.resolve("icons/icon-192x192.png").isFile)
        assertFalse(webMainResources.resolve("registerServiceWorker.js").exists())
        assertFalse(webMainResources.resolve("manifest.json").exists())
        assertFalse(webMainResources.resolve("icons").exists())
        assertContains(
            webApp.resourcesDir(sourceSetName = "wasmJsMain").resolve("registerServiceWorker.js").readText(),
            "wasm-specific",
        )
        assertContains(
            projectDir.resolve("build/dist/wasmJs/productionExecutable").resolve("manifest.json").readText(),
            "wasm-specific manifest",
        )
        assertFalse(
            projectDir
                .resolve("build/dist/js/productionExecutable")
                .resolve("manifest.json")
                .readText()
                .contains("wasm-specific"),
            "the js page was built with the wasm-specific manifest",
        )
        listOf(
            "build/dist/wasmJs/productionExecutable",
            "build/dist/js/productionExecutable",
        ).forEach { outputDirPath ->
            assertTrue(
                projectDir.resolve(outputDirPath).resolve("serviceWorker.js").isFile,
                "serviceWorker.js in $outputDirPath",
            )
        }
    }
}
