package dev.yuyuyuyuyu.composepwa

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File

@DisableCachingByDefault(because = "Not worth caching")
abstract class InitComposePwa : DefaultTask() {
    @get:Internal
    abstract val projectDirectory: DirectoryProperty

    @get:Input
    abstract val webTargetName: Property<String>

    @get:Input
    abstract val declaredWebTargetNames: ListProperty<String>

    @get:Input
    abstract val workboxConfigPath: Property<String>

    @get:Input
    @get:Optional
    abstract val serviceWorkerSourcePath: Property<String>

    @get:Input
    @get:Optional
    abstract val oldWorkboxConfigFileName: Property<String>

    @TaskAction
    fun deployPwaFiles() {
        val projectDir = projectDirectory.get().asFile
        oldWorkboxConfigFileName.orNull?.let { oldFileName ->
            failIfOldWorkboxConfigExists(
                projectDir = projectDir,
                oldFileName = oldFileName,
                newConfigPath = workboxConfigPath.get(),
            )
        }

        val target = WebTarget.valueOf(webTargetName.get())
        resolveTargetResourcesDirPath(projectDir = projectDir, candidateDirPaths = target.candidateResourcesDirPaths)

        if (projectDir.resolve(WORKBOX_INPUTS_DIR_PATH).exists()) {
            failIfPwaAssetsConflict(target = target)
            restoreAssetsLoadedByIndexHtml(target = target)
        } else {
            val targetsWithIndexHtml =
                declaredWebTargetNames.get().map(WebTarget::valueOf).filter { declaredTarget ->
                    findTargetResourcesDirPath(
                        projectDir = projectDir,
                        candidateDirPaths = declaredTarget.candidateResourcesDirPaths,
                    ) != null
                }
            targetsWithIndexHtml.forEach { failIfPwaAssetsConflict(target = it) }
            targetsWithIndexHtml.forEach { setUpWebPage(target = it) }
        }

        createMissingWorkboxInputs()
    }

    private fun setUpWebPage(target: WebTarget) {
        deployRegistrationScriptIfMissing(target = target)
        deployManifestAndIconsIfMissing(target = target)

        val indexHtmlFile = indexHtmlDir(target = target).resolve("index.html")
        val original = indexHtmlFile.readText(Charsets.UTF_8)
        val updated = ensureNecessaryHtmlTags(original)
        if (updated != original) {
            indexHtmlFile.writeText(updated, Charsets.UTF_8)
        }
    }

    private fun restoreAssetsLoadedByIndexHtml(target: WebTarget) {
        val indexHtml = indexHtmlDir(target = target).resolve("index.html").readText(Charsets.UTF_8)
        if (loadsDefaultRegistrationScript(html = indexHtml)) deployRegistrationScriptIfMissing(target = target)
        if (loadsDefaultManifest(html = indexHtml)) deployManifestAndIconsIfMissing(target = target)
    }

    private fun createMissingWorkboxInputs() {
        listOfNotNull(serviceWorkerSourcePath.orNull, workboxConfigPath.get()).forEach { workboxInputPath ->
            val workboxInputFile = projectDirectory.get().asFile.resolve(workboxInputPath)
            copyBundledFileIfMissing(fileName = workboxInputFile.name, destDir = workboxInputFile.parentFile)
        }
    }

    private fun failIfPwaAssetsConflict(target: WebTarget) {
        val conflicts =
            findPwaAssetConflicts(
                projectDir = projectDirectory.get().asFile,
                candidateDirPaths = target.candidateResourcesDirPaths,
                bundledAssets = bundledPwaAssets(),
            )
        if (conflicts.isNotEmpty()) {
            throw GradleException(pwaAssetConflictMessage(conflicts))
        }
    }

    private fun deployRegistrationScriptIfMissing(target: WebTarget) {
        deployDir(fileName = "registerServiceWorker.js", target = target)?.let { destDir ->
            copyBundledFileIfMissing(fileName = "registerServiceWorker.js", destDir = destDir)
        }
    }

    private fun deployManifestAndIconsIfMissing(target: WebTarget) {
        deployDir(fileName = "manifest.json", target = target)?.let { destDir ->
            if (candidateDirs(target = target).none { it.resolve("icons").exists() }) {
                unzipBundledArchiveIfMissing(
                    archiveFileName = "icons.zip",
                    targetDirName = "icons",
                    destDir = destDir,
                )
            }
            copyBundledFileIfMissing(fileName = "manifest.json", destDir = destDir)
        }
    }

    private fun deployDir(
        fileName: String,
        target: WebTarget,
    ): File? {
        val projectDir = projectDirectory.get().asFile
        return when {
            candidateDirs(target = target).any { it.resolve(fileName).exists() } -> {
                null
            }

            projectDir.resolve(target.sibling.ownResourcesDirPath).resolve(fileName).exists() -> {
                projectDir.resolve(target.ownResourcesDirPath)
            }

            else -> {
                indexHtmlDir(target = target)
            }
        }
    }

    private fun indexHtmlDir(target: WebTarget): File {
        val projectDir = projectDirectory.get().asFile
        return projectDir.resolve(
            resolveTargetResourcesDirPath(
                projectDir = projectDir,
                candidateDirPaths = target.candidateResourcesDirPaths,
            ),
        )
    }

    private fun candidateDirs(target: WebTarget): List<File> =
        target.candidateResourcesDirPaths.map { projectDirectory.get().asFile.resolve(it) }
}
