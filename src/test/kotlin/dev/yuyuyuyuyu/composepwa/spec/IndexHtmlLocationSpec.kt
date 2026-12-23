package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import dev.yuyuyuyuyu.composepwa.spec.support.readBundledFile
import dev.yuyuyuyuyu.composepwa.spec.support.readBundledIcon
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IndexHtmlLocationSpec {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should put the PWA files next to index.html in {0}")
    @CsvSource(
        "webMain, wasmJsBrowserDistribution, build/dist/wasmJs/productionExecutable",
        "wasmJsMain, wasmJsBrowserDistribution, build/dist/wasmJs/productionExecutable",
        "jsMain, jsBrowserDistribution, build/dist/js/productionExecutable",
        "commonMain, wasmJsBrowserDistribution, build/dist/wasmJs/productionExecutable",
    )
    fun `should put the PWA files next to index html`(
        sourceSetName: String,
        taskName: String,
        outputDirPath: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = sourceSetName)

        // Act
        webApp.runTasks(taskName)

        // Assert
        val resources = webApp.resourcesDir(sourceSetName = sourceSetName)
        assertTrue(actual = projectDir.resolve(outputDirPath).resolve("service-worker.js").isFile)
        assertEquals(
            expected = readBundledFile(fileName = "manifest.json"),
            actual = resources.resolve("manifest.json").readText(),
        )
        assertEquals(
            expected = readBundledFile(fileName = "register-service-worker.js"),
            actual = resources.resolve("register-service-worker.js").readText(),
        )
        assertContentEquals(
            expected = readBundledIcon(relativePath = "icons/icon-192x192.png"),
            actual = resources.resolve("icons/icon-192x192.png").readBytes(),
        )
        val indexHtml = resources.resolve("index.html").readText()
        assertContains(
            charSequence = indexHtml,
            other = """<script type="application/javascript" src="register-service-worker.js"></script>""",
        )
        assertContains(charSequence = indexHtml, other = """<link rel="manifest" href="manifest.json">""")
        listOf("webMain", "wasmJsMain", "jsMain", "commonMain").minus(sourceSetName).forEach { otherSourceSetName ->
            assertFalse(
                actual = webApp.resourcesDir(sourceSetName = otherSourceSetName).exists(),
                message = "files were generated into $otherSourceSetName",
            )
        }
    }
}
