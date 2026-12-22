package dev.yuyuyuyuyu.composepwa

import java.io.File

internal const val SERVICE_WORKER_FILE_NAME = "service-worker.js"
private const val OLD_SERVICE_WORKER_FILE_NAME = "serviceWorker.js"

internal fun placeOldServiceWorkerThatLoadsNewOne(browserDistributionDir: File) {
    browserDistributionDir
        .resolve(OLD_SERVICE_WORKER_FILE_NAME)
        .writeText("""importScripts("$SERVICE_WORKER_FILE_NAME");""" + "\n")
}

internal fun deleteOldServiceWorker(browserDistributionDir: File) {
    browserDistributionDir.resolve(OLD_SERVICE_WORKER_FILE_NAME).delete()
}
