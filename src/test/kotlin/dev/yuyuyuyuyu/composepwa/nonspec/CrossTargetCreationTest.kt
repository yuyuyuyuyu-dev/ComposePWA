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
            relativePath = "src/wasmJsMain/resources/register-service-worker.js",
            content = "// wasm-specific service worker registration\n",
        )
        webApp.write(
            relativePath = "src/wasmJsMain/resources/manifest.json",
            content = """{ "name": "wasm-specific manifest" }""",
        )
        webApp.write(relativePath = "src/wasmJsMain/resources/icons/icon-192x192.png", content = "wasm-specific icon\n")

        // Act
        webApp.runTasks("wasmJsBrowserDistribution", "jsBrowserDistribution")

        // Assert
        val jsMainResources = webApp.resourcesDir(sourceSetName = "jsMain")
        val webMainResources = webApp.resourcesDir(sourceSetName = "webMain")
        assertTrue(actual = jsMainResources.resolve("register-service-worker.js").isFile)
        assertTrue(actual = jsMainResources.resolve("manifest.json").isFile)
        assertTrue(actual = jsMainResources.resolve("icons/icon-192x192.png").isFile)
        assertFalse(actual = webMainResources.resolve("register-service-worker.js").exists())
        assertFalse(actual = webMainResources.resolve("manifest.json").exists())
        assertFalse(actual = webMainResources.resolve("icons").exists())
        assertContains(
            charSequence =
                webApp
                    .resourcesDir(sourceSetName = "wasmJsMain")
                    .resolve("register-service-worker.js")
                    .readText(),
            other = "wasm-specific",
        )
        assertContains(
            charSequence =
                projectDir
                    .resolve("build/dist/wasmJs/productionExecutable")
                    .resolve("manifest.json")
                    .readText(),
            other = "wasm-specific manifest",
        )
        assertFalse(
            actual =
                projectDir
                    .resolve("build/dist/js/productionExecutable")
                    .resolve("manifest.json")
                    .readText()
                    .contains("wasm-specific"),
            message = "the js page was built with the wasm-specific manifest",
        )
        listOf(
            "build/dist/wasmJs/productionExecutable",
            "build/dist/js/productionExecutable",
        ).forEach { outputDirPath ->
            assertTrue(
                actual = projectDir.resolve(outputDirPath).resolve("service-worker.js").isFile,
                message = "service-worker.js in $outputDirPath",
            )
        }
    }
}
