package dev.yuyuyuyuyu.composepwa.nonspec

import dev.yuyuyuyuyu.composepwa.PINNED_WORKBOX_CLI
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class RenovateTest {
    @field:TempDir
    lateinit var reportDir: File

    private fun runRenovateWithoutUpdating(reportFile: File) {
        val process =
            ProcessBuilder(
                "npx",
                "--yes",
                "renovate@latest",
                "--platform=local",
                "--dry-run=extract",
                "--enabled-managers=custom.regex",
                "--report-type=file",
                "--report-path=${reportFile.path}",
            ).redirectErrorStream(true)
                .start()
        val output = process.inputStream.bufferedReader().readText()
        assertEquals(expected = 0, actual = process.waitFor(), message = "Renovate failed:\n$output")
    }

    private fun readFoundPackages(reportFile: File): List<String> =
        Json
            .parseToJsonElement(reportFile.readText())
            .jsonObject
            .getValue("repositories")
            .jsonObject
            .getValue("local")
            .jsonObject
            .getValue("packageFiles")
            .jsonObject["regex"]
            ?.jsonArray
            .orEmpty()
            .flatMap { packageFile -> packageFile.jsonObject.getValue("deps").jsonArray }
            .map(::nameAndVersion)

    private fun nameAndVersion(foundPackage: JsonElement): String {
        val name = foundPackage.jsonObject["depName"]?.jsonPrimitive?.content
        val version = foundPackage.jsonObject["currentValue"]?.jsonPrimitive?.content
        return "$name@$version"
    }

    @Test
    fun `should let Renovate find the Workbox CLI version`() {
        // Arrange
        val reportFile = reportDir.resolve("renovate-report.json")

        // Act
        runRenovateWithoutUpdating(reportFile = reportFile)

        // Assert
        assertContains(iterable = readFoundPackages(reportFile = reportFile), element = PINNED_WORKBOX_CLI)
    }
}
