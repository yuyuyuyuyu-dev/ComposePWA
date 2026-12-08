package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.BrowserDistribution
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse

class MissingIndexHtmlSpec {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should fail helpfully when index html is missing from a Wasm build`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)

        // Act
        val result = webApp.buildAndFail(BrowserDistribution.Wasm.taskName)

        // Assert
        assertContains(result.output, "ComposePWA needs your web app's index.html")
        listOf("webMain", "wasmJsMain", "commonMain").forEach { sourceSetName ->
            assertContains(result.output, "src/$sourceSetName/resources/index.html")
        }
        assertFalse(
            result.output.contains("src/jsMain/resources/index.html"),
            "a wasm build must not search the js target source set",
        )
    }

    @Test
    fun `should fail helpfully when index html is missing from a JS build`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)

        // Act
        val result = webApp.buildAndFail(BrowserDistribution.Js.taskName)

        // Assert
        assertContains(result.output, "ComposePWA needs your web app's index.html")
        listOf("webMain", "jsMain", "commonMain").forEach { sourceSetName ->
            assertContains(result.output, "src/$sourceSetName/resources/index.html")
        }
        assertFalse(
            result.output.contains("src/wasmJsMain/resources/index.html"),
            "a js build must not search the wasm target source set",
        )
    }
}
