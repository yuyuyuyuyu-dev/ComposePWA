package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import dev.yuyuyuyuyu.composepwa.spec.support.readBundledFile
import dev.yuyuyuyuyu.composepwa.spec.support.readBundledIcon
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PerTargetIndexHtmlTest {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should turn each target's own index html into a PWA`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "wasmJsMain")
        webApp.writeIndexHtml(sourceSetName = "jsMain")

        // Act
        webApp.runTasks("wasmJsBrowserDistribution", "jsBrowserDistribution")

        // Assert
        listOf(
            "build/dist/wasmJs/productionExecutable",
            "build/dist/js/productionExecutable",
        ).forEach { outputDirPath ->
            assertTrue(
                actual = projectDir.resolve(outputDirPath).resolve("service-worker.js").isFile,
                message = "service-worker.js in $outputDirPath",
            )
        }
        listOf("wasmJsMain", "jsMain").forEach { sourceSetName ->
            val resources = webApp.resourcesDir(sourceSetName = sourceSetName)
            assertEquals(
                expected = readBundledFile(fileName = "manifest.json"),
                actual = resources.resolve("manifest.json").readText(),
                message = "manifest.json in $sourceSetName",
            )
            assertEquals(
                expected = readBundledFile(fileName = "register-service-worker.js"),
                actual = resources.resolve("register-service-worker.js").readText(),
                message = "register-service-worker.js in $sourceSetName",
            )
            assertContentEquals(
                expected = readBundledIcon(relativePath = "icons/icon-192x192.png"),
                actual = resources.resolve("icons/icon-192x192.png").readBytes(),
                message = "icons in $sourceSetName",
            )
            val indexHtml = resources.resolve("index.html").readText()
            assertContains(
                charSequence = indexHtml,
                other = """<script type="application/javascript" src="register-service-worker.js"></script>""",
            )
            assertContains(charSequence = indexHtml, other = """<link rel="manifest" href="manifest.json">""")
        }
        listOf("webMain", "commonMain").forEach { sourceSetName ->
            assertFalse(
                actual = webApp.resourcesDir(sourceSetName = sourceSetName).exists(),
                message = "files were generated into $sourceSetName",
            )
        }
    }
}
