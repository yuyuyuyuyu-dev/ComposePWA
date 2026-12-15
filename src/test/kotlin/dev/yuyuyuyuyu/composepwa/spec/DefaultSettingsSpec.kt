package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.Chromium
import dev.yuyuyuyuyu.composepwa.spec.support.DistributionServer
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultSettingsSpec {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should build an app that works offline with the default settings`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")
        Chromium.open().use { chromium ->
            DistributionServer(rootDir = projectDir.resolve("build/dist/wasmJs/productionExecutable")).use { server ->
                chromium.visit(url = server.url)
                chromium.waitForServiceWorkerToControlPage()
            }

            // Act
            chromium.goOffline()
            chromium.reload()

            // Assert
            assertTrue(actual = chromium.hasStartedApp(), message = "the app did not start offline")
            assertEquals(expected = emptyList(), actual = chromium.errorsOnPage)
        }
    }
}
