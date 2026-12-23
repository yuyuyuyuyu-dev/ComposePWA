package dev.yuyuyuyuyu.composepwa.nonspec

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
import kotlin.test.assertTrue

class PwaAssetsTest {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should add the PWA assets and tags for {0}")
    @CsvSource(
        textBlock = """
            Wasm,               wasmJsBrowserDistribution,               build/dist/wasmJs/productionExecutable
            Js,                 jsBrowserDistribution,                   build/dist/js/productionExecutable
            Compatibility mode, composeCompatibilityBrowserDistribution, build/dist/composeWebCompatibility/productionExecutable
""",
    )
    fun `should add the PWA assets and tags for each distribution`(
        distributionName: String,
        taskName: String,
        outputDirPath: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.runTasks(taskName)

        // Assert
        val resources = webApp.resourcesDir(sourceSetName = "webMain")
        val dist = projectDir.resolve(outputDirPath)
        assertTrue(
            actual = dist.resolve("service-worker.js").isFile,
            message = "no service worker was built for $distributionName",
        )
        assertEquals(
            expected = readBundledFile(fileName = "workbox-config.cjs"),
            actual = projectDir.resolve("compose-pwa/workbox-config.cjs").readText(),
        )
        assertEquals(
            expected = readBundledFile(fileName = "manifest.json"),
            actual = resources.resolve("manifest.json").readText(),
        )
        assertEquals(
            expected = readBundledFile(fileName = "register-service-worker.js"),
            actual = resources.resolve("register-service-worker.js").readText(),
        )
        listOf("72x72", "96x96", "128x128", "144x144", "152x152", "192x192", "384x384", "512x512").forEach { size ->
            assertContentEquals(
                expected = readBundledIcon(relativePath = "icons/icon-$size.png"),
                actual = resources.resolve("icons/icon-$size.png").readBytes(),
                message = "icons/icon-$size.png",
            )
        }
        val indexHtml = resources.resolve("index.html").readText()
        assertContains(
            charSequence = indexHtml,
            other = """<script type="application/javascript" src="register-service-worker.js"></script>""",
        )
        assertContains(charSequence = indexHtml, other = """<link rel="manifest" href="manifest.json">""")
    }
}
