package dev.yuyuyuyuyu.composepwa.nonspec.support

import dev.yuyuyuyuyu.composepwa.spec.support.Chromium

class NonSpecChromium private constructor() : Chromium() {
    fun title(): String = page.title()

    fun reloadUntilTitleIs(title: String) {
        repeat(MAX_RELOADS) {
            page.reload()
            if (page.title() == title) return
            page.waitForTimeout(MILLISECONDS_BETWEEN_RELOADS)
        }
    }

    companion object {
        private const val MAX_RELOADS = 10
        private const val MILLISECONDS_BETWEEN_RELOADS = 1000.0

        fun open(): NonSpecChromium = NonSpecChromium()
    }
}
