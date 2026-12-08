package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.BrowserDistribution
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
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
    @CsvSource("Wasm, jsMain", "Js, wasmJsMain")
    fun `should not use the other target's index html`(
        distribution: BrowserDistribution,
        otherTargetSourceSetName: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = otherTargetSourceSetName)

        // Act
        val result = webApp.buildAndFail(distribution.taskName)

        // Assert
        assertContains(result.output, "ComposePWA needs your web app's index.html")
        assertFalse(
            webApp.resourcesDir(sourceSetName = otherTargetSourceSetName).resolve("manifest.json").exists(),
            "PWA files were generated next to the other target's index.html",
        )
    }
}
