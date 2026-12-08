package dev.yuyuyuyuyu.composepwa.spec.support

enum class BrowserDistribution(
    val taskName: String,
    val directoryName: String,
) {
    Wasm(taskName = "wasmJsBrowserDistribution", directoryName = "wasmJs"),
    Js(taskName = "jsBrowserDistribution", directoryName = "js"),
    Compatibility(taskName = "composeCompatibilityBrowserDistribution", directoryName = "composeWebCompatibility"),
}
