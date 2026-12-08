package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.spec.support.BrowserDistribution
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class InjectManifestOwnServiceWorkerTest {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should build both service workers from the project's own one`() {
        // Arrange
        val ownServiceWorker = "// own service worker\nconsole.log(self.__WB_MANIFEST);\n"
        val webApp = WebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.write(relativePath = "serviceWorker.js", content = ownServiceWorker)

        // Act
        webApp.build(BrowserDistribution.Wasm.taskName, BrowserDistribution.Js.taskName)

        // Assert
        assertEquals(
            ownServiceWorker,
            projectDir.resolve("serviceWorker.js").readText(),
            "the project's own serviceWorker.js was changed",
        )
        listOf(BrowserDistribution.Wasm, BrowserDistribution.Js).forEach { distribution ->
            val serviceWorker =
                webApp.distributionDir(distribution = distribution).resolve("serviceWorker.js").readText()
            assertContains(serviceWorker, "// own service worker")
            assertContains(serviceWorker, "\"url\":\"index.html\"")
        }
    }
}
