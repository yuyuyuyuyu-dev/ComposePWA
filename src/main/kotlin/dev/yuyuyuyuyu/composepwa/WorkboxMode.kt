package dev.yuyuyuyuyu.composepwa

enum class WorkboxMode(
    internal val command: String,
    internal val workboxConfigFileName: String,
    internal val serviceWorkerSourceFileName: String?,
) {
    GenerateSW(
        command = "generateSW",
        workboxConfigFileName = "workbox-config.cjs",
        serviceWorkerSourceFileName = null,
    ),

    @ExperimentalInjectManifest
    InjectManifest(
        command = "injectManifest",
        workboxConfigFileName = "workbox-inject-manifest-config.cjs",
        serviceWorkerSourceFileName = "serviceWorker.js",
    ),
}
