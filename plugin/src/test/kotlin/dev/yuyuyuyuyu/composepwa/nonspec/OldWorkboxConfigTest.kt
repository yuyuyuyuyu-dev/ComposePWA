package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.BrowserDistribution
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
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
    @CsvSource("Wasm, workbox-config-for-wasm", "Js, workbox-config-for-js")
    fun `should ask to move the settings out of the old config`(
        distribution: BrowserDistribution,
        oldConfigBaseName: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.write(relativePath = "$oldConfigBaseName.js", content = "// edited config\n")

        // Act
        val result = webApp.buildAndFail(distribution.taskName)

        // Assert
        assertContains(result.output, "Move your settings from $oldConfigBaseName.js into workbox-config.cjs")
        assertContains(projectDir.resolve("$oldConfigBaseName.js").readText(), "edited config")
        assertFalse(
            projectDir.resolve("workbox-config.cjs").exists(),
            "a default config was created next to the old one",
        )
    }
}
