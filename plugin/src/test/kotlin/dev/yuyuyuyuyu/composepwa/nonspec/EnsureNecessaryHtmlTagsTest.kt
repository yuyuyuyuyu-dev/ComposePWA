package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.ensureNecessaryHtmlTags
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

class EnsureNecessaryHtmlTagsTest {
    @Test
    fun `should return the same instance when both tags are already present`() {
        // Arrange
        val html =
            """
            <!doctype html>
            <html lang="en">
              <head>
                <meta charset="UTF-8" />
                <title>composeApp</title>
                <script type="application/javascript" src="registerServiceWorker.js"></script>
                <link rel="manifest" href="manifest.json" />
              </head>
              <body></body>
            </html>
            """.trimIndent()

        // Act
        val result = ensureNecessaryHtmlTags(html)

        // Assert
        assertSame(html, result)
    }

    @Test
    fun `should recognize tags reformatted by a formatter`() {
        // Arrange
        val html =
            """
            <!doctype html>
            <html lang="en">
              <head>
                <meta charset="UTF-8" />
                <title>composeApp</title>
                <script
                  type="application/javascript"
                  src="registerServiceWorker.js"
                ></script>
                <link rel="manifest" href="manifest.json" />
              </head>
              <body></body>
            </html>
            """.trimIndent()

        // Act
        val result = ensureNecessaryHtmlTags(html)

        // Assert
        assertSame(html, result)
    }

    @Test
    fun `should insert both missing tags without reformatting the rest`() {
        // Arrange
        val html =
            """
            <!doctype html>
            <html lang="en">
              <head>
                <meta charset="UTF-8" />
                <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                <title>composeApp</title>
                <link type="text/css" rel="stylesheet" href="styles.css" />
              </head>
              <body></body>
            </html>
            """.trimIndent()
        val expected =
            """
            <!doctype html>
            <html lang="en">
              <head>
                <meta charset="UTF-8" />
                <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                <title>composeApp</title>
                <link type="text/css" rel="stylesheet" href="styles.css" />
                <script type="application/javascript" src="registerServiceWorker.js"></script>
                <link rel="manifest" href="manifest.json">
              </head>
              <body></body>
            </html>
            """.trimIndent()

        // Act
        val result = ensureNecessaryHtmlTags(html)

        // Assert
        assertEquals(expected, result)
    }

    @Test
    fun `should insert only the missing tag`() {
        // Arrange
        val html =
            """
            <!doctype html>
            <html lang="en">
              <head>
                <meta charset="UTF-8" />
                <script type="application/javascript" src="registerServiceWorker.js"></script>
              </head>
              <body></body>
            </html>
            """.trimIndent()
        val expected =
            """
            <!doctype html>
            <html lang="en">
              <head>
                <meta charset="UTF-8" />
                <script type="application/javascript" src="registerServiceWorker.js"></script>
                <link rel="manifest" href="manifest.json">
              </head>
              <body></body>
            </html>
            """.trimIndent()

        // Act
        val result = ensureNecessaryHtmlTags(html)

        // Assert
        assertEquals(expected, result)
    }

    @Test
    fun `should change nothing on a second run`() {
        // Arrange
        val html =
            """
            <!doctype html>
            <html lang="en">
              <head>
                <meta charset="UTF-8" />
                <title>composeApp</title>
              </head>
              <body></body>
            </html>
            """.trimIndent()

        // Act
        val once = ensureNecessaryHtmlTags(html)
        val twice = ensureNecessaryHtmlTags(once)

        // Assert
        assertEquals(once, twice)
        assertSame(once, twice)
    }

    @Test
    fun `should insert tags using the file's existing line endings`() {
        // Arrange
        val crlf =
            listOf(
                "<!doctype html>",
                "<html lang=\"en\">",
                "  <head>",
                "    <meta charset=\"UTF-8\" />",
                "  </head>",
                "  <body></body>",
                "</html>",
            ).joinToString("\r\n")
        val script = """<script type="application/javascript" src="registerServiceWorker.js"></script>"""
        val link = """<link rel="manifest" href="manifest.json">"""

        // Act
        val result = ensureNecessaryHtmlTags(crlf)

        // Assert
        assertFalse(
            result.replace("\r\n", "").contains('\n'),
            "an inserted tag introduced a lone LF into a CRLF document",
        )
        assertContains(result, "\r\n    $script\r\n")
        assertContains(result, "\r\n    $link\r\n")
    }
}
