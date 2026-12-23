package dev.yuyuyuyuyu.composepwa

import org.gradle.api.GradleException
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

internal fun bundledPwaAssets(): Map<String, ByteArray> {
    val assets = linkedMapOf<String, ByteArray>()
    listOf("register-service-worker.js", "manifest.json").forEach { fileName ->
        assets[fileName] = bundledResource(fileName).openStream().use { it.readBytes() }
    }
    forEachBundledZipEntry("icons.zip") { entry, zis ->
        if (!entry.isDirectory) {
            assets[entry.name] = zis.readBytes()
        }
    }
    return assets
}

internal fun copyBundledFileIfMissing(
    fileName: String,
    destDir: File,
) {
    val destFile = File(destDir, fileName)
    if (destFile.exists()) return
    destDir.mkdirs()
    bundledResource(fileName).openStream().use { inputStream ->
        Files.copy(inputStream, destFile.toPath())
    }
}

internal fun unzipBundledArchiveIfMissing(
    archiveFileName: String,
    targetDirName: String,
    destDir: File,
) {
    if (destDir.resolve(targetDirName).exists()) return
    forEachBundledZipEntry(archiveFileName) { entry, zis ->
        writeEntry(zis, entry, destDir)
    }
}

private fun bundledResource(fileName: String): URL =
    ComposePwa::class.java.classLoader.getResource(fileName)
        ?: throw GradleException("Error: $fileName is not found.")

private fun forEachBundledZipEntry(
    archiveFileName: String,
    action: (ZipEntry, ZipInputStream) -> Unit,
) {
    bundledResource(archiveFileName).openStream().use { inputStream ->
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                action(entry, zis)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }
}

private fun writeEntry(
    zis: ZipInputStream,
    entry: ZipEntry,
    destDir: File,
) {
    val outFile = File(destDir, entry.name)
    if (entry.isDirectory) {
        outFile.mkdirs()
    } else {
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            zis.copyTo(fos)
        }
    }
}
