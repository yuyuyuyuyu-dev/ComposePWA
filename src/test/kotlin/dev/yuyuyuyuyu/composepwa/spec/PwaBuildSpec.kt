package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.Chromium
import dev.yuyuyuyuyu.composepwa.spec.support.DistributionServer
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import kotlin.test.assertEquals

class PwaBuildSpec {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should build {0} as a PWA")
    @CsvSource(
        textBlock = """
            Wasm,               wasmJsBrowserDistribution,               build/dist/wasmJs/productionExecutable
            Js,                 jsBrowserDistribution,                   build/dist/js/productionExecutable
            Compatibility mode, composeCompatibilityBrowserDistribution, build/dist/composeWebCompatibility/productionExecutable
""",
    )
    fun `should build each distribution as a PWA`(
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
        DistributionServer(rootDir = projectDir.resolve(outputDirPath)).use { server ->
            Chromium.open().use { chromium ->
                chromium.visit(url = server.url)
                assertEquals(
                    expected = emptyList(),
                    actual = chromium.installabilityErrors(),
                    message = "Chromium cannot install $distributionName as a PWA",
                )
            }
        }
    }

    @ParameterizedTest(name = "should build {0} as a PWA in injectManifest mode")
    @CsvSource(
        textBlock = """
            Wasm,               wasmJsBrowserDistribution,               build/dist/wasmJs/productionExecutable
            Js,                 jsBrowserDistribution,                   build/dist/js/productionExecutable
            Compatibility mode, composeCompatibilityBrowserDistribution, build/dist/composeWebCompatibility/productionExecutable
""",
    )
    fun `should build each distribution as a PWA in injectManifest mode`(
        distributionName: String,
        taskName: String,
        outputDirPath: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.runTasks(taskName)

        // Assert
        DistributionServer(rootDir = projectDir.resolve(outputDirPath)).use { server ->
            Chromium.open().use { chromium ->
                chromium.visit(url = server.url)
                assertEquals(
                    expected = emptyList(),
                    actual = chromium.installabilityErrors(),
                    message = "Chromium cannot install $distributionName as a PWA in injectManifest mode",
                )
            }
        }
    }
}
