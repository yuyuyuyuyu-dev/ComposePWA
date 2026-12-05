package dev.yuyuyuyuyu.composepwa

import org.gradle.api.GradleException
import java.io.File

internal fun failIfOldWorkboxConfigExists(
    projectDir: File,
    oldFileName: String,
) {
    if (!File(projectDir, oldFileName).exists()) return
    throw GradleException(
        "ComposePWA now reads the Workbox config from $WORKBOX_CONFIG_FILE_NAME, " +
            "so it no longer reads $oldFileName.\n" +
            "Move your settings from $oldFileName into $WORKBOX_CONFIG_FILE_NAME and delete $oldFileName, " +
            "or just delete $oldFileName if you never edited it.",
    )
}
