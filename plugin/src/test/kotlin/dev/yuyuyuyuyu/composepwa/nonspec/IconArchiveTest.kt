package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse

class IconArchiveTest {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should leave no macOS metadata from the icon archive`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        val resources = webApp.resourcesDir(sourceSetName = "webMain")
        val dist = projectDir.resolve("build/dist/wasmJs/productionExecutable")
        assertFalse(actual = resources.resolve("__MACOSX").exists())
        assertFalse(actual = resources.resolve("icons/.DS_Store").exists())
        assertFalse(actual = dist.resolve("__MACOSX").exists())
    }
}
