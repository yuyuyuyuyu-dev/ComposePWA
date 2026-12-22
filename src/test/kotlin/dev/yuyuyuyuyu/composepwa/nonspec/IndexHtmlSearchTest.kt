package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import kotlin.test.assertContains
import kotlin.test.assertFalse

class IndexHtmlSearchTest {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should not use the index.html in {1} for {0}")
    @CsvSource("wasmJsBrowserDistribution, jsMain", "jsBrowserDistribution, wasmJsMain")
    fun `should not use the other target's index html`(
        taskName: String,
        otherTargetSourceSetName: String,
    ) {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = otherTargetSourceSetName)

        // Act
        val result = webApp.runTasksExpectingFailure(taskName)

        // Assert
        assertContains(charSequence = result.output, other = "ComposePWA needs your web app's index.html")
        assertFalse(
            actual = webApp.resourcesDir(sourceSetName = otherTargetSourceSetName).resolve("manifest.json").exists(),
            message = "PWA files were generated next to the other target's index.html",
        )
    }
}
