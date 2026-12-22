package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains

class InjectManifestOptInTest {
    @field:TempDir
    lateinit var projectDir: File

    @Test
    fun `should refuse injectManifest mode without the opt-in`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir, usesInjectManifest = true)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.replaceText(
            relativePath = "build.gradle.kts",
            oldText = "@OptIn(ExperimentalInjectManifest::class)\n",
            newText = "",
        )

        // Act
        val result = webApp.runTasksExpectingFailure("wasmJsBrowserDistribution")

        // Assert
        assertContains(
            charSequence = result.output,
            other = "put @OptIn(ExperimentalInjectManifest::class) on the composePwa block.",
        )
    }
}
