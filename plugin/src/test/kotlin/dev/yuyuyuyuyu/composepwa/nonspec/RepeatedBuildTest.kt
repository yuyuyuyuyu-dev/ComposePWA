package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class RepeatedBuildTest {
    @field:TempDir
    lateinit var projectDir: File

    private fun projectFiles(): Map<String, List<Byte>> =
        projectDir
            .walk()
            .onEnter { it.name !in setOf("build", ".gradle", ".kotlin") }
            .filter { it.isFile }
            .associate { it.relativeTo(projectDir).path to it.readBytes().toList() }

    @Test
    fun `should change nothing in the project on a second build`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution", "jsBrowserDistribution", "composeCompatibilityBrowserDistribution")
        val projectFilesAfterFirstBuild = projectFiles()

        // Act
        webApp.runTasks("wasmJsBrowserDistribution", "jsBrowserDistribution", "composeCompatibilityBrowserDistribution")

        // Assert
        assertEquals(expected = projectFilesAfterFirstBuild.keys, actual = projectFiles().keys)
        projectFilesAfterFirstBuild.forEach { (relativePath, contentAfterFirstBuild) ->
            assertEquals(
                expected = contentAfterFirstBuild,
                actual = projectFiles().getValue(relativePath),
                message = "the second build rewrote $relativePath",
            )
        }
    }
}
