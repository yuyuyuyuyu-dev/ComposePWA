package dev.yuyuyuyuyu.composepwa.spec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class CompatibilityModeSpec {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should build the compatibility mode distribution as a PWA`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.runTasks("composeCompatibilityBrowserDistribution")

        // Assert
        val dist = projectDir.resolve("build/dist/composeWebCompatibility/productionExecutable")
        assertTrue(actual = dist.resolve("serviceWorker.js").isFile)
    }
}
