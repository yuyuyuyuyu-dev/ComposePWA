package dev.yuyuyuyuyu.composepwa

import org.gradle.api.GradleException
import java.io.File

internal fun failIfOldWorkboxConfigExists(
    projectDir: File,
    oldFileName: String,
    newConfigPath: String,
) {
    if (!File(projectDir, oldFileName).exists()) return
    throw GradleException(
        "ComposePWA now reads the Workbox config from $newConfigPath, " +
            "so it no longer reads $oldFileName.\n" +
            "Move your settings from $oldFileName into $newConfigPath and delete $oldFileName, " +
            "or just delete $oldFileName if you never edited it.",
    )
}
