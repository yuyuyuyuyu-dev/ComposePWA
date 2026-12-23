package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
import dev.yuyuyuyuyu.composepwa.spec.support.readBundledFile
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DuplicatedAssetsTest {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should fail helpfully when the same PWA asset is in two source sets`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "commonMain")
        webApp.write(
            relativePath = "src/commonMain/resources/register-service-worker.js",
            content = "// own service worker registration\n",
        )
        webApp.write(
            relativePath = "src/webMain/resources/register-service-worker.js",
            content = readBundledFile(fileName = "register-service-worker.js"),
        )

        // Act
        val result = webApp.runTasksExpectingFailure("wasmJsBrowserDistribution")

        // Assert
        val outputLines = result.output.lines()
        assertContains(
            charSequence = result.output,
            other = "ComposePWA found the same PWA asset in more than one resources directory",
        )
        assertContains(charSequence = result.output, other = "register-service-worker.js is in:")
        assertContains(
            charSequence = result.output,
            other =
                "- src/webMain/resources/register-service-worker.js (identical to the bundled default; safe to delete)",
        )
        assertTrue(
            actual = outputLines.any { it.endsWith("- src/commonMain/resources/register-service-worker.js") },
            message = "the customized copy is missing or mislabeled",
        )
        assertFalse(
            actual = result.output.contains("is a duplicate but no duplicate handling strategy has been set"),
            message = "the build reached the cryptic Gradle duplicate error instead of failing early",
        )
    }

    @Test
    fun `should list every duplicated PWA asset in one report`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.write(
            relativePath = "src/webMain/resources/register-service-worker.js",
            content = "// own service worker registration\n",
        )
        webApp.write(
            relativePath = "src/commonMain/resources/register-service-worker.js",
            content = "// own service worker registration\n",
        )
        webApp.write(relativePath = "src/webMain/resources/manifest.json", content = """{ "name": "own manifest" }""")
        webApp.write(
            relativePath = "src/wasmJsMain/resources/manifest.json",
            content = """{ "name": "own manifest" }""",
        )

        // Act
        val result = webApp.runTasksExpectingFailure("wasmJsBrowserDistribution")

        // Assert
        assertContains(charSequence = result.output, other = "register-service-worker.js is in:")
        assertContains(charSequence = result.output, other = "manifest.json is in:")
    }
}
