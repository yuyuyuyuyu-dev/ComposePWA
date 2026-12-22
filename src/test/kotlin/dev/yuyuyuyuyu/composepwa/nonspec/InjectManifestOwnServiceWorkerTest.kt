package dev.yuyuyuyuyu.composepwa.nonspec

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
        webApp.write(relativePath = "compose-pwa/base-service-worker.js", content = ownServiceWorker)

        // Act
        webApp.runTasks("wasmJsBrowserDistribution", "jsBrowserDistribution")

        // Assert
        assertEquals(
            expected = ownServiceWorker,
            actual = projectDir.resolve("compose-pwa/base-service-worker.js").readText(),
            message = "the project's own compose-pwa/base-service-worker.js was changed",
        )
        listOf(
            "build/dist/wasmJs/productionExecutable",
            "build/dist/js/productionExecutable",
        ).forEach { outputDirPath ->
            val serviceWorker =
                projectDir.resolve(outputDirPath).resolve("service-worker.js").readText()
            assertContains(charSequence = serviceWorker, other = "// own service worker")
            assertContains(charSequence = serviceWorker, other = """"url":"index.html"""")
        }
    }
}
