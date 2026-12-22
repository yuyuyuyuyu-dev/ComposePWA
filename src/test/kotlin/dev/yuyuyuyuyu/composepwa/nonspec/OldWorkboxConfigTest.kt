package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import kotlin.test.assertContains
import kotlin.test.assertFalse

class OldWorkboxConfigTest {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should ask to move the settings out of {1}.js")
    @CsvSource("wasmJsBrowserDistribution, workbox-config-for-wasm", "jsBrowserDistribution, workbox-config-for-js")
    fun `should ask to move the settings out of the old config`(
        taskName: String,
        oldConfigBaseName: String,
    ) {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.write(relativePath = "$oldConfigBaseName.js", content = "// edited config\n")

        // Act
        val result = webApp.runTasksExpectingFailure(taskName)

        // Assert
        assertContains(
            charSequence = result.output,
            other = "Move your settings from $oldConfigBaseName.js into compose-pwa/workbox-config.cjs",
        )
        assertContains(charSequence = projectDir.resolve("$oldConfigBaseName.js").readText(), other = "edited config")
        assertFalse(
            actual = projectDir.resolve("compose-pwa/workbox-config.cjs").exists(),
            message = "a default config was created next to the old one",
        )
    }
}
