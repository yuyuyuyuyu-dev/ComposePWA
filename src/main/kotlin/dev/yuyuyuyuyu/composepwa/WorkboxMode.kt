package dev.yuyuyuyuyu.composepwa

internal const val WORKBOX_INPUTS_DIR_PATH = "compose-pwa"

enum class WorkboxMode(
    internal val command: String,
    internal val workboxConfigPath: String,
    internal val serviceWorkerSourcePath: String?,
) {
    GenerateSW(
        command = "generateSW",
        workboxConfigPath = "$WORKBOX_INPUTS_DIR_PATH/workbox-config.cjs",
        serviceWorkerSourcePath = null,
    ),

    @ExperimentalInjectManifest
    InjectManifest(
        command = "injectManifest",
        workboxConfigPath = "$WORKBOX_INPUTS_DIR_PATH/workbox-inject-manifest-config.cjs",
        serviceWorkerSourcePath = "$WORKBOX_INPUTS_DIR_PATH/base-service-worker.js",
    ),
}
