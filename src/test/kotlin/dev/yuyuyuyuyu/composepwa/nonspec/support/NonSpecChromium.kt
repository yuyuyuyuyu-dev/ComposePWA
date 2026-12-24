package dev.yuyuyuyuyu.composepwa.nonspec.support

import dev.yuyuyuyuyu.composepwa.spec.support.Chromium

class NonSpecChromium private constructor() : Chromium() {
    init {
        page.addInitScript(
            """
            navigator.serviceWorker.addEventListener("controllerchange", () => {
              window.hasServiceWorkerBeenReplaced = true;
            });
            """.trimIndent(),
        )
    }

    fun title(): String = page.title()

    fun waitForServiceWorkerToBeReplaced() {
        page.waitForFunction(
            """
            () =>
              window.hasServiceWorkerBeenReplaced === true &&
              navigator.serviceWorker.controller.state === "activated"
            """.trimIndent(),
        )
    }

    fun waitForServiceWorkerToBeActivated(fileName: String) {
        page.waitForFunction(
            """
            (fileName) => {
              const controller = navigator.serviceWorker.controller;
              return controller?.scriptURL.endsWith("/" + fileName) && controller.state === "activated";
            }
            """.trimIndent(),
            fileName,
        )
    }

    companion object {
        fun open(): NonSpecChromium = NonSpecChromium()
    }
}
