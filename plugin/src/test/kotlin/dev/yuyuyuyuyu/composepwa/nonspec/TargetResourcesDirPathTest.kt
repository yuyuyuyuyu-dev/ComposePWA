package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.WebTarget
import dev.yuyuyuyuyu.composepwa.findTargetResourcesDirPath
import dev.yuyuyuyuyu.composepwa.resolveTargetResourcesDirPath
import org.gradle.api.GradleException
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

class TargetResourcesDirPathTest {
    @field:TempDir
    lateinit var projectDir: File

    private fun createIndexHtml(sourceSetName: String): File {
        val resourcesDir = projectDir.resolve("src/$sourceSetName/resources").apply { mkdirs() }
        return File(resourcesDir, "index.html").apply { writeText("<html></html>") }
    }

    @Test
    fun `should find index html in webMain`() {
        // Arrange
        createIndexHtml("webMain")

        // Act & Assert
        assertEquals(
            "src/webMain/resources",
            findTargetResourcesDirPath(projectDir, WebTarget.Wasm.candidateResourcesDirPaths),
        )
    }

    @Test
    fun `should find index html in wasmJsMain`() {
        // Arrange
        createIndexHtml("wasmJsMain")

        // Act & Assert
        assertEquals(
            "src/wasmJsMain/resources",
            findTargetResourcesDirPath(projectDir, WebTarget.Wasm.candidateResourcesDirPaths),
        )
    }

    @Test
    fun `should find index html in jsMain`() {
        // Arrange
        createIndexHtml("jsMain")

        // Act & Assert
        assertEquals(
            "src/jsMain/resources",
            findTargetResourcesDirPath(projectDir, WebTarget.Js.candidateResourcesDirPaths),
        )
    }

    @Test
    fun `should find index html in commonMain`() {
        // Arrange
        createIndexHtml("commonMain")

        // Act & Assert
        assertEquals(
            "src/commonMain/resources",
            findTargetResourcesDirPath(projectDir, WebTarget.Wasm.candidateResourcesDirPaths),
        )
    }

    @Test
    fun `should not search jsMain for a wasm build`() {
        // Arrange
        createIndexHtml("jsMain")

        // Act & Assert
        assertNull(findTargetResourcesDirPath(projectDir, WebTarget.Wasm.candidateResourcesDirPaths))
    }

    @Test
    fun `should not search wasmJsMain for a js build`() {
        // Arrange
        createIndexHtml("wasmJsMain")

        // Act & Assert
        assertNull(findTargetResourcesDirPath(projectDir, WebTarget.Js.candidateResourcesDirPaths))
    }

    @Test
    fun `should use the first candidate directory that contains an index html`() {
        // Arrange
        createIndexHtml("wasmJsMain")
        createIndexHtml("commonMain")

        // Act & Assert
        assertEquals(
            "src/wasmJsMain/resources",
            findTargetResourcesDirPath(projectDir, WebTarget.Wasm.candidateResourcesDirPaths),
        )
    }

    @Test
    fun `should ignore a directory named index html`() {
        // Arrange
        projectDir.resolve("src/webMain/resources/index.html").mkdirs()

        // Act & Assert
        assertNull(findTargetResourcesDirPath(projectDir, WebTarget.Wasm.candidateResourcesDirPaths))
    }

    @Test
    fun `should fail listing exactly the searched locations`() {
        // Act
        val exception =
            assertFailsWith<GradleException> {
                resolveTargetResourcesDirPath(projectDir, WebTarget.Wasm.candidateResourcesDirPaths)
            }

        // Assert
        val message = exception.message.orEmpty()
        assertContains(message, "needs your web app's index.html")
        assertContains(message, "src/webMain/resources/index.html")
        assertContains(message, "src/wasmJsMain/resources/index.html")
        assertContains(message, "src/commonMain/resources/index.html")
        assertFalse("src/jsMain/resources/index.html" in message)
    }
}
