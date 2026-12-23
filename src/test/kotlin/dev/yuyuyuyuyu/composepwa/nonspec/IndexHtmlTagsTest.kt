package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.nonspec.support.NonSpecWebApp
import dev.yuyuyuyuyu.composepwa.spec.support.INDEX_HTML
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class IndexHtmlTagsTest {
    @field:TempDir
    lateinit var projectDir: File

    private val scriptTag = """<script type="application/javascript" src="register-service-worker.js"></script>"""
    private val manifestTag = """<link rel="manifest" href="manifest.json">"""

    @Test
    fun `should add both missing tags without reformatting the rest`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        assertEquals(
            expected =
                """
                <!doctype html>
                <html lang="en">
                  <head>
                    <meta charset="UTF-8" />
                    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                    <title>ComposePWA test web app</title>
                    $scriptTag
                    $manifestTag
                  </head>
                  <body>
                    <script type="application/javascript" src="web-app.js"></script>
                  </body>
                </html>

                """.trimIndent(),
            actual = webApp.resourcesDir(sourceSetName = "webMain").resolve("index.html").readText(),
        )
    }

    @Test
    fun `should add only the missing tag`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(
            sourceSetName = "webMain",
            html =
                """
                <!doctype html>
                <html lang="en">
                  <head>
                    <meta charset="UTF-8" />
                    $scriptTag
                  </head>
                  <body></body>
                </html>

                """.trimIndent(),
        )

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        assertEquals(
            expected =
                """
                <!doctype html>
                <html lang="en">
                  <head>
                    <meta charset="UTF-8" />
                    $scriptTag
                    $manifestTag
                  </head>
                  <body></body>
                </html>

                """.trimIndent(),
            actual = webApp.resourcesDir(sourceSetName = "webMain").resolve("index.html").readText(),
        )
    }

    @Test
    fun `should keep the CRLF line endings of index html`() {
        // Arrange
        val webApp = NonSpecWebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain", html = INDEX_HTML.replace("\n", "\r\n"))

        // Act
        webApp.runTasks("wasmJsBrowserDistribution")

        // Assert
        val indexHtml = webApp.resourcesDir(sourceSetName = "webMain").resolve("index.html").readText()
        assertContains(charSequence = indexHtml, other = "\r\n    $scriptTag\r\n")
        assertContains(charSequence = indexHtml, other = "\r\n    $manifestTag\r\n")
        assertFalse(
            actual = indexHtml.replace("\r\n", "").contains('\n'),
            message = "an added tag brought a lone LF into a CRLF file",
        )
    }
}
