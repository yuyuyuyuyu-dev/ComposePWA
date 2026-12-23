package dev.yuyuyuyuyu.composepwa

import org.gradle.api.GradleException
import org.jsoup.Jsoup
import java.io.File
import java.security.MessageDigest

private const val OLD_REGISTRATION_SCRIPT_FILE_NAME = "registerServiceWorker.js"

private val sha256OfOldBundledRegistrationScripts =
    setOf(
        "6d8828364f3cdf881e96541cf4e837f335e7f781b6fe9952c5e01e34497b86de",
        "04e932d6b8d90f77e818e01b449a4bf10f1bd691459829a2c278e5f99dbfbd08",
    )

internal fun failIfOldRegistrationScriptIsUsed(
    projectDir: File,
    resourcesDirPaths: List<String>,
) {
    val oldScripts =
        resourcesDirPaths
            .map { "$it/$OLD_REGISTRATION_SCRIPT_FILE_NAME" }
            .filter { projectDir.resolve(it).isFile }
    val indexHtmlsWithOldTag =
        resourcesDirPaths
            .map { "$it/index.html" }
            .filter { projectDir.resolve(it).isFile && loadsOldRegistrationScript(projectDir.resolve(it)) }
    if (oldScripts.isEmpty() && indexHtmlsWithOldTag.isEmpty()) return

    throw GradleException(
        buildString {
            append("ComposePWA renamed $OLD_REGISTRATION_SCRIPT_FILE_NAME to register-service-worker.js, ")
            appendLine("but your project still uses the old name:")
            oldScripts.forEach { scriptPath ->
                append("  - $scriptPath")
                if (isOldBundledDefault(projectDir.resolve(scriptPath))) {
                    append(" (identical to the old bundled default; safe to delete)")
                }
                appendLine()
            }
            indexHtmlsWithOldTag.forEach { appendLine("  - $it (loads $OLD_REGISTRATION_SCRIPT_FILE_NAME)") }
            appendLine()
            append("If you never edited $OLD_REGISTRATION_SCRIPT_FILE_NAME, delete it and ")
            appendLine("remove the script tag that loads it from index.html. The next build adds the new ones.")
            append("If you edited it, rename it to register-service-worker.js and ")
            append("change the script tag in index.html to load the new name.")
        },
    )
}

private fun loadsOldRegistrationScript(indexHtmlFile: File): Boolean =
    Jsoup
        .parse(indexHtmlFile.readText(Charsets.UTF_8))
        .selectFirst("script[src=$OLD_REGISTRATION_SCRIPT_FILE_NAME]") != null

private fun isOldBundledDefault(scriptFile: File): Boolean {
    val digest = MessageDigest.getInstance("SHA-256").digest(scriptFile.readBytes())
    val sha256 = digest.joinToString(separator = "") { "%02x".format(it) }
    return sha256 in sha256OfOldBundledRegistrationScripts
}
