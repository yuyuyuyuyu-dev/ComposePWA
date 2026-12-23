package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
import dev.yuyuyuyuyu.composepwa.spec.support.INDEX_HTML
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class OldRegistrationScriptTest {
    @field:TempDir
    lateinit var projectDir: File

    private val oldScriptTag = """<script type="application/javascript" src="registerServiceWorker.js"></script>"""
    private val indexHtmlWithOldTag = INDEX_HTML.replace(oldValue = "</head>", newValue = "$oldScriptTag</head>")

    @Test
    fun `should ask to rename an edited old registration script`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain", html = indexHtmlWithOldTag)
        webApp.write(
            relativePath = "src/webMain/resources/registerServiceWorker.js",
            content = """console.log("edited");""",
        )

        // Act
        val result = webApp.runTasksExpectingFailure("wasmJsBrowserDistribution")

        // Assert
        assertContains(charSequence = result.output, other = "rename it to register-service-worker.js")
        assertContains(
            charSequence = result.output,
            other = "src/webMain/resources/index.html (loads registerServiceWorker.js)",
        )
        assertFalse(actual = "safe to delete" in result.output)
        val resources = webApp.resourcesDir(sourceSetName = "webMain")
        assertEquals(expected = indexHtmlWithOldTag, actual = resources.resolve("index.html").readText())
        assertEquals(
            expected = setOf("index.html", "registerServiceWorker.js"),
            actual = resources.list()?.toSet(),
        )
        assertFalse(actual = projectDir.resolve("compose-pwa").exists())
    }

    @Test
    fun `should ask to remove an old tag even if the old registration script is gone`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain", html = indexHtmlWithOldTag)

        // Act
        val result = webApp.runTasksExpectingFailure("jsBrowserDistribution")

        // Assert
        assertContains(
            charSequence = result.output,
            other = "src/webMain/resources/index.html (loads registerServiceWorker.js)",
        )
    }
}
