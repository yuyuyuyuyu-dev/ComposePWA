package dev.yuyuyuyuyu.composepwa

import org.gradle.api.GradleException
import java.io.File

internal fun findTargetResourcesDirPath(
    projectDir: File,
    candidateDirPaths: List<String>,
): String? = candidateDirPaths.firstOrNull { File(projectDir, "$it/index.html").isFile }

internal fun resolveTargetResourcesDirPath(
    projectDir: File,
    candidateDirPaths: List<String>,
): String =
    findTargetResourcesDirPath(projectDir, candidateDirPaths)
        ?: throw GradleException(
            "ComposePWA needs your web app's index.html, but could not find it. Searched:\n" +
                candidateDirPaths.joinToString("\n") { "  - $it/index.html" },
        )
