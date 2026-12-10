package dev.yuyuyuyuyu.composepwa

import java.io.File

internal data class PwaAssetCopy(
    val dirPath: String,
    val isBundledDefault: Boolean,
)

internal data class PwaAssetConflict(
    val relativePath: String,
    val copies: List<PwaAssetCopy>,
)

internal fun findPwaAssetConflicts(
    projectDir: File,
    candidateDirPaths: List<String>,
    bundledAssets: Map<String, ByteArray>,
): List<PwaAssetConflict> =
    bundledAssets.mapNotNull { (relativePath, bundledBytes) ->
        val copies =
            candidateDirPaths
                .map { dirPath -> dirPath to File(projectDir, "$dirPath/$relativePath") }
                .filter { (_, file) -> file.isFile }
                .map { (dirPath, file) ->
                    PwaAssetCopy(
                        dirPath = dirPath,
                        isBundledDefault = file.readBytes().contentEquals(bundledBytes),
                    )
                }
        if (copies.size > 1) PwaAssetConflict(relativePath, copies) else null
    }

internal fun pwaAssetConflictMessage(conflicts: List<PwaAssetConflict>): String =
    buildString {
        append("ComposePWA found the same PWA asset in more than one resources directory. ")
        append("Gradle merges those directories into one page and cannot pick one, ")
        appendLine("so keep exactly one copy of each:")
        conflicts.forEach { conflict ->
            appendLine()
            appendLine("  ${conflict.relativePath} is in:")
            conflict.copies.forEach { copy ->
                append("    - ${copy.dirPath}/${conflict.relativePath}")
                if (copy.isBundledDefault) {
                    append(" (identical to the bundled default; safe to delete)")
                }
                appendLine()
            }
        }
    }
