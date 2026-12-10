package dev.yuyuyuyuyu.composepwa.spec.support

import java.util.zip.ZipInputStream

fun readBundledFile(fileName: String): String =
    checkNotNull(WebApp::class.java.getResource("/$fileName")) { "$fileName is not bundled with ComposePWA" }.readText()

fun readBundledIcon(relativePath: String): ByteArray =
    ZipInputStream(checkNotNull(WebApp::class.java.getResourceAsStream("/icons.zip"))).use { iconArchive ->
        checkNotNull(generateSequence { iconArchive.nextEntry }.firstOrNull { it.name == relativePath }) {
            "$relativePath is not in the bundled icons.zip"
        }
        iconArchive.readBytes()
    }
