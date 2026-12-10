package dev.yuyuyuyuyu.composepwa

import org.gradle.api.GradleException
import java.io.File

private const val WORKBOX_LIBRARIES_DIR_NAME = "workbox"

internal fun placeWorkboxLibraries(
    copiedLibrariesParentDir: File,
    browserDistributionDir: File,
) {
    val copiedLibrariesDir =
        copiedLibrariesParentDir
            .listFiles { file -> file.isDirectory && file.name.startsWith("workbox-v") }
            ?.singleOrNull()
            ?: throw GradleException(
                "ComposePWA expected workbox-cli copyLibraries to create one workbox-v* directory in " +
                    "$copiedLibrariesParentDir, but it did not.",
            )
    copiedLibrariesDir.copyRecursively(
        target = browserDistributionDir.resolve(WORKBOX_LIBRARIES_DIR_NAME),
        overwrite = true,
    )
}
