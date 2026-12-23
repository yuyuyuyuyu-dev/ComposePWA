package dev.yuyuyuyuyu.composepwa

import org.jsoup.Jsoup

internal fun ensureNecessaryHtmlTags(html: String): String {
    val missingTags = missingNecessaryHeadTags(html)
    val closeHeadIndex = html.indexOf("</head>", ignoreCase = true)
    if (missingTags.isEmpty() || closeHeadIndex < 0) return html

    val lineStart = html.lastIndexOf('\n', closeHeadIndex - 1) + 1
    val lineEnding = if (html.contains("\r\n")) "\r\n" else "\n"
    val indent = headContentIndent(html, lineStart)
    val insertion = missingTags.joinToString(separator = "") { "$indent$it$lineEnding" }

    return html.substring(0, lineStart) + insertion + html.substring(lineStart)
}

private fun missingNecessaryHeadTags(html: String): List<String> {
    val head = Jsoup.parse(html).head()
    return buildList {
        if (head.selectFirst("script[src=register-service-worker.js][type=application/javascript]") == null) {
            add("""<script type="application/javascript" src="register-service-worker.js"></script>""")
        }
        if (head.selectFirst("link[rel=manifest][href=manifest.json]") == null) {
            add("""<link rel="manifest" href="manifest.json">""")
        }
    }
}

private fun headContentIndent(
    html: String,
    headCloseLineStart: Int,
): String {
    val lastContentLine =
        html
            .take(headCloseLineStart)
            .lineSequence()
            .lastOrNull { it.isNotBlank() }
            .orEmpty()
    return lastContentLine.takeWhile { it == ' ' || it == '\t' }
}
