package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.BrowserDistribution
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import dev.yuyuyuyuyu.composepwa.spec.support.readBundledFile
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DuplicatedAssetsSpec {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should fail helpfully when the same PWA asset is in two source sets`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "commonMain")
        webApp.write(
            relativePath = "src/commonMain/resources/registerServiceWorker.js",
            content = "// own service worker registration\n",
        )
        webApp.write(
            relativePath = "src/webMain/resources/registerServiceWorker.js",
            content = readBundledFile(fileName = "registerServiceWorker.js"),
        )

        // Act
        val result = webApp.buildAndFail(BrowserDistribution.Wasm.taskName)

        // Assert
        val outputLines = result.output.lines()
        assertContains(result.output, "ComposePWA found the same PWA asset in more than one resources directory")
        assertContains(result.output, "registerServiceWorker.js is in:")
        assertContains(
            result.output,
            "- src/webMain/resources/registerServiceWorker.js (identical to the bundled default; safe to delete)",
        )
        assertTrue(
            outputLines.any { it.endsWith("- src/commonMain/resources/registerServiceWorker.js") },
            "the customized copy is missing or mislabeled",
        )
        assertFalse(
            result.output.contains("is a duplicate but no duplicate handling strategy has been set"),
            "the build reached the cryptic Gradle duplicate error instead of failing early",
        )
    }
}
