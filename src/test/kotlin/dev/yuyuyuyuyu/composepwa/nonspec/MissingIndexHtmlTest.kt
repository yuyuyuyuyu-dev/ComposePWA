package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse

class MissingIndexHtmlTest {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should fail helpfully when index html is missing from a Wasm build`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)

        // Act
        val result = webApp.runTasksExpectingFailure("wasmJsBrowserDistribution")

        // Assert
        assertContains(charSequence = result.output, other = "ComposePWA needs your web app's index.html")
        listOf("webMain", "wasmJsMain", "commonMain").forEach { sourceSetName ->
            assertContains(charSequence = result.output, other = "src/$sourceSetName/resources/index.html")
        }
        assertFalse(
            actual = result.output.contains("src/jsMain/resources/index.html"),
            message = "a wasm build must not search the js target source set",
        )
    }

    @Test
    fun `should fail helpfully when index html is missing from a JS build`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)

        // Act
        val result = webApp.runTasksExpectingFailure("jsBrowserDistribution")

        // Assert
        assertContains(charSequence = result.output, other = "ComposePWA needs your web app's index.html")
        listOf("webMain", "jsMain", "commonMain").forEach { sourceSetName ->
            assertContains(charSequence = result.output, other = "src/$sourceSetName/resources/index.html")
        }
        assertFalse(
            actual = result.output.contains("src/wasmJsMain/resources/index.html"),
            message = "a js build must not search the wasm target source set",
        )
    }
}
