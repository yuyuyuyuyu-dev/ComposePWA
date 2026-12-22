package dev.yuyuyuyuyu.composepwa

import groovy.json.JsonOutput
import java.io.File

internal const val WORKBOX_CONFIG_PLACEHOLDER = "set-by-composepwa"

internal fun generatedWorkboxConfig(
    workboxConfigPath: String,
    workboxConfigFile: File,
    distributionDir: File,
    serviceWorkerSourceFile: File?,
): String {
    val valuesSetByComposePwa =
        buildMap {
            put("globDirectory", distributionDir.absolutePath)
            put("swDest", distributionDir.resolve(SERVICE_WORKER_FILE_NAME).absolutePath)
            serviceWorkerSourceFile?.let { put("swSrc", it.absolutePath) }
        }
    val placeholder = JsonOutput.toJson(WORKBOX_CONFIG_PLACEHOLDER)
    val messageStart = JsonOutput.toJson("In $workboxConfigPath, set ")
    val messageEnd =
        JsonOutput.toJson(" back to \"$WORKBOX_CONFIG_PLACEHOLDER\". ComposePWA sets it for each build.")
    return """
        |const config = require(${JsonOutput.toJson(workboxConfigFile.absolutePath)});
        |
        |for (const key of ${JsonOutput.toJson(valuesSetByComposePwa.keys.toList())}) {
        |  if (key in config && config[key] !== $placeholder) {
        |    throw new Error($messageStart + key + $messageEnd);
        |  }
        |}
        |
        |module.exports = {
        |  ...config,
        |  ...${JsonOutput.toJson(valuesSetByComposePwa)},
        |};
        |
        """.trimMargin()
}
