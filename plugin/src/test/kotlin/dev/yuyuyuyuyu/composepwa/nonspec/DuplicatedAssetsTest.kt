package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.BrowserDistribution
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains

class DuplicatedAssetsTest {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should list every duplicated PWA asset in one report`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.write(
            relativePath = "src/webMain/resources/registerServiceWorker.js",
            content = "// own service worker registration\n",
        )
        webApp.write(
            relativePath = "src/commonMain/resources/registerServiceWorker.js",
            content = "// own service worker registration\n",
        )
        webApp.write(relativePath = "src/webMain/resources/manifest.json", content = "{ \"name\": \"own manifest\" }\n")
        webApp.write(
            relativePath = "src/wasmJsMain/resources/manifest.json",
            content = "{ \"name\": \"own manifest\" }\n",
        )

        // Act
        val result = webApp.buildAndFail(BrowserDistribution.Wasm.taskName)

        // Assert
        assertContains(result.output, "registerServiceWorker.js is in:")
        assertContains(result.output, "manifest.json is in:")
    }
}
