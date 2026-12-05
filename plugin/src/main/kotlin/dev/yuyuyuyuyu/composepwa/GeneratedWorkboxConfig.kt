package dev.yuyuyuyuyu.composepwa

import groovy.json.JsonOutput
import java.io.File

internal const val WORKBOX_CONFIG_FILE_NAME = "workbox-config.cjs"
internal const val WORKBOX_CONFIG_PLACEHOLDER = "set-by-composepwa"

internal fun generatedWorkboxConfig(
    workboxConfigFile: File,
    distributionDir: File,
): String {
    val placeholder = JsonOutput.toJson(WORKBOX_CONFIG_PLACEHOLDER)
    val messageStart = JsonOutput.toJson("In $WORKBOX_CONFIG_FILE_NAME, set ")
    val messageEnd =
        JsonOutput.toJson(" back to \"$WORKBOX_CONFIG_PLACEHOLDER\". ComposePWA sets it for each build.")
    return """
        |const config = require(${JsonOutput.toJson(workboxConfigFile.absolutePath)});
        |
        |for (const key of ["globDirectory", "swDest"]) {
        |  if (key in config && config[key] !== $placeholder) {
        |    throw new Error($messageStart + key + $messageEnd);
        |  }
        |}
        |
        |module.exports = {
        |  ...config,
        |  globDirectory: ${JsonOutput.toJson(distributionDir.absolutePath)},
        |  swDest: ${JsonOutput.toJson(distributionDir.resolve("serviceWorker.js").absolutePath)},
        |};
        |
        """.trimMargin()
}
