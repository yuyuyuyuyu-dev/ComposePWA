package dev.yuyuyuyuyu.composepwa

internal enum class WebTarget(
    val targetName: String,
    private val workboxConfigBaseName: String,
) {
    Wasm("wasmJs", "workbox-config-for-wasm"),
    Js("js", "workbox-config-for-js"),
    ;

    fun oldWorkboxConfigFileName(mode: WorkboxMode): String? =
        when (mode) {
            WorkboxMode.GenerateSW -> "$workboxConfigBaseName.js"
            WorkboxMode.InjectManifest -> null
        }

    val generatedWorkboxConfigFileName: String = "$workboxConfigBaseName.cjs"

    val targetSourceSetName: String = "${targetName}Main"
    val initTaskName: String = "initComposePwaFor$name"
    val initWorkboxConfigTaskName: String = "initWorkboxConfigFor$name"
    val buildAsPwaTaskName: String = "build${name}AsPwa"
    val copyWorkboxLibrariesTaskName: String = "copyWorkboxLibrariesFor$name"
    val processResourcesTaskName: String = "${targetName}ProcessResources"
    val browserDistributionTaskName: String = "${targetName}BrowserDistribution"

    val pwaBuild: PwaBuild
        get() =
            PwaBuild(
                distributionTaskName = browserDistributionTaskName,
                initWorkboxConfigTaskName = initWorkboxConfigTaskName,
                buildAsPwaTaskName = buildAsPwaTaskName,
                copyWorkboxLibrariesTaskName = copyWorkboxLibrariesTaskName,
                generatedWorkboxConfigFileName = generatedWorkboxConfigFileName,
                copiedWorkboxLibrariesDirName = targetName,
            )

    val ownResourcesDirPath: String = "src/$targetSourceSetName/resources"

    val candidateResourcesDirPaths: List<String> =
        listOf("src/webMain/resources", ownResourcesDirPath, "src/commonMain/resources")

    val sibling: WebTarget get() = if (this == Wasm) Js else Wasm
}
