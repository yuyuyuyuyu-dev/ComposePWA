package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.Chromium
import dev.yuyuyuyuyu.composepwa.spec.support.DistributionServer
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultSettingsSpec {
    @field:TempDir
    lateinit var projectDir: File

    @ParameterizedTest(name = "should build {0} as an app that works offline with the default settings")
    @CsvSource(
        textBlock = """
            Wasm,               wasmJsBrowserDistribution,               build/dist/wasmJs/productionExecutable
            Js,                 jsBrowserDistribution,                   build/dist/js/productionExecutable
            Compatibility mode, composeCompatibilityBrowserDistribution, build/dist/composeWebCompatibility/productionExecutable
""",
    )
    fun `should build each distribution as an app that works offline with the default settings`(
        distributionName: String,
        taskName: String,
        outputDirPath: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks(taskName)
        Chromium.open().use { chromium ->
            DistributionServer(rootDir = projectDir.resolve(outputDirPath)).use { server ->
                chromium.visit(url = server.url)
                chromium.waitForServiceWorkerToControlPage()
            }

            // Act
            chromium.goOffline()
            chromium.reload()

            // Assert
            assertTrue(actual = chromium.hasStartedApp(), message = "$distributionName did not start offline")
            assertEquals(expected = emptyList(), actual = chromium.errorsOnPage)
        }
    }

    @ParameterizedTest(
        name = "should build {0} as an app that works offline with the default settings in injectManifest mode",
    )
    @CsvSource(
        textBlock = """
            Wasm,               wasmJsBrowserDistribution,               build/dist/wasmJs/productionExecutable
            Js,                 jsBrowserDistribution,                   build/dist/js/productionExecutable
            Compatibility mode, composeCompatibilityBrowserDistribution, build/dist/composeWebCompatibility/productionExecutable
""",
    )
    fun `should build each distribution as an app that works offline with the default settings in injectManifest mode`(
        distributionName: String,
        taskName: String,
        outputDirPath: String,
    ) {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks(taskName)
        Chromium.open().use { chromium ->
            DistributionServer(rootDir = projectDir.resolve(outputDirPath)).use { server ->
                chromium.visit(url = server.url)
                chromium.waitForServiceWorkerToControlPage()
            }

            // Act
            chromium.goOffline()
            chromium.reload()

            // Assert
            assertTrue(
                actual = chromium.hasStartedApp(),
                message = "$distributionName did not start offline in injectManifest mode",
            )
            assertEquals(expected = emptyList(), actual = chromium.errorsOnPage)
        }
    }
}
