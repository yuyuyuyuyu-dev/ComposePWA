package dev.yuyuyuyuyu.composepwa

internal data class PwaBuild(
    val distributionTaskName: String,
    val initWorkboxConfigTaskName: String,
    val buildAsPwaTaskName: String,
    val copyWorkboxLibrariesTaskName: String,
    val generatedWorkboxConfigFileName: String,
    val copiedWorkboxLibrariesDirName: String,
)
