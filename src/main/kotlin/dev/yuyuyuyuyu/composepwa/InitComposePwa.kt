package dev.yuyuyuyuyu.composepwa

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

@DisableCachingByDefault(because = "Not worth caching")
abstract class InitComposePwa : DefaultTask() {
    @get:Internal
    abstract val projectDirectory: DirectoryProperty

    @get:Input
    abstract val candidateResourcesDirPaths: ListProperty<String>

    @get:Input
    abstract val ownResourcesDirPath: Property<String>

    @get:Input
    abstract val siblingResourcesDirPath: Property<String>

    @TaskAction
    fun deployPwaFiles() {
        val projectDir = projectDirectory.get().asFile
        val candidateDirPaths = candidateResourcesDirPaths.get()
        val indexHtmlDir = File(projectDir, resolveTargetResourcesDirPath(projectDir, candidateDirPaths))

        val conflicts = findPwaAssetConflicts(projectDir, candidateDirPaths, bundledPwaAssets())
        if (conflicts.isNotEmpty()) {
            throw GradleException(pwaAssetConflictMessage(conflicts))
        }

        val candidateDirs = candidateDirPaths.map { File(projectDir, it) }

        deployDir("registerServiceWorker.js", candidateDirs, indexHtmlDir)?.let { destDir ->
            copyBundledFileIfMissing("registerServiceWorker.js", destDir)
        }

        deployDir("manifest.json", candidateDirs, indexHtmlDir)?.let { destDir ->
            if (candidateDirs.none { it.resolve("icons").exists() }) {
                unzipBundledArchiveIfMissing("icons.zip", targetDirName = "icons", destDir = destDir)
            }
            copyBundledFileIfMissing("manifest.json", destDir)
        }

        ensureNecessaryHtmlTagsIn(indexHtmlDir.resolve("index.html"))
    }

    private fun deployDir(
        fileName: String,
        candidateDirs: List<File>,
        indexHtmlDir: File,
    ): File? {
        val projectDir = projectDirectory.get().asFile
        return when {
            candidateDirs.any { it.resolve(fileName).exists() } -> {
                null
            }

            File(projectDir, siblingResourcesDirPath.get()).resolve(fileName).exists() -> {
                File(projectDir, ownResourcesDirPath.get())
            }

            else -> {
                indexHtmlDir
            }
        }
    }

    private fun bundledPwaAssets(): Map<String, ByteArray> {
        val assets = linkedMapOf<String, ByteArray>()
        listOf("registerServiceWorker.js", "manifest.json").forEach { fileName ->
            assets[fileName] = bundledResource(fileName).openStream().use { it.readBytes() }
        }
        forEachBundledZipEntry("icons.zip") { entry, zis ->
            if (!entry.isDirectory) {
                assets[entry.name] = zis.readBytes()
            }
        }
        return assets
    }

    private fun bundledResource(fileName: String): URL =
        this::class.java.classLoader.getResource(fileName)
            ?: throw GradleException("Error: $fileName is not found.")

    private fun copyBundledFileIfMissing(
        fileName: String,
        destDir: File,
    ) {
        val destFile = File(destDir, fileName)
        if (destFile.exists()) return
        destFile.parentFile?.mkdirs()
        bundledResource(fileName).openStream().use { inputStream ->
            Files.copy(inputStream, destFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun unzipBundledArchiveIfMissing(
        archiveFileName: String,
        targetDirName: String,
        destDir: File,
    ) {
        if (destDir.resolve(targetDirName).exists()) return
        forEachBundledZipEntry(archiveFileName) { entry, zis ->
            writeEntry(zis, entry, destDir)
        }
    }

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

    private fun ensureNecessaryHtmlTagsIn(indexHtmlFile: File) {
        val original = indexHtmlFile.readText(Charsets.UTF_8)
        val updated = ensureNecessaryHtmlTags(original)

        if (updated != original) {
            indexHtmlFile.writeText(updated, Charsets.UTF_8)
        }
    }
}
