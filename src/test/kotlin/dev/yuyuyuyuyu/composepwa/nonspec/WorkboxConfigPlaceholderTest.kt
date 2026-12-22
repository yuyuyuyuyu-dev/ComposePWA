package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
import dev.yuyuyuyuyu.composepwa.spec.support.readBundledFile
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains

class WorkboxConfigPlaceholderTest {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should ask to set globDirectory back to the placeholder`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        val changedConfig =
            readBundledFile(fileName = "workbox-config.cjs").replace(
                "globDirectory: \"set-by-composepwa\"",
                "globDirectory: \"build/dist/wasmJs/productionExecutable/\"",
            )
        assertContains(
            charSequence = changedConfig,
            other = "globDirectory: \"build/dist/wasmJs/productionExecutable/\"",
        )
        webApp.write(relativePath = "compose-pwa/workbox-config.cjs", content = changedConfig)

        // Act
        val result = webApp.runTasksExpectingFailure("wasmJsBrowserDistribution")

        // Assert
        assertContains(
            charSequence = result.output,
            other = "In compose-pwa/workbox-config.cjs, set globDirectory back to \"set-by-composepwa\".",
        )
    }

    @Test
    fun `should ask to set swSrc back to the placeholder in injectManifest mode`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        val changedConfig =
            readBundledFile(fileName = "workbox-inject-manifest-config.cjs").replace(
                "swSrc: \"set-by-composepwa\"",
                "swSrc: \"base-service-worker.js\"",
            )
        assertContains(charSequence = changedConfig, other = "swSrc: \"base-service-worker.js\"")
        webApp.write(relativePath = "compose-pwa/workbox-inject-manifest-config.cjs", content = changedConfig)

        // Act
        val result = webApp.runTasksExpectingFailure("wasmJsBrowserDistribution")

        // Assert
        assertContains(
            charSequence = result.output,
            other = "In compose-pwa/workbox-inject-manifest-config.cjs, set swSrc back to \"set-by-composepwa\".",
        )
    }
}
