package dev.yuyuyuyuyu.composepwa.spec.support

import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import java.io.File
import kotlin.io.path.createTempDirectory

class Chromium private constructor(
    private val playwright: Playwright,
    private val profileDir: File,
) : AutoCloseable {
    private val browser: BrowserContext =
        playwright
            .chromium()
            .launchPersistentContext(
                profileDir.toPath(),
                BrowserType.LaunchPersistentContextOptions().setChannel("chromium"),
            )
    private val page: Page = browser.pages().first()
    private val pageErrors = mutableListOf<String>().also { pageErrors -> page.onPageError { pageErrors += it } }

    val errorsOnPage: List<String> get() = pageErrors.toList()

    fun visit(url: String) {
        page.navigate(url)
    }

    fun installabilityErrors(): List<String> =
        browser
            .newCDPSession(page)
            .send("Page.getInstallabilityErrors")
            .getAsJsonArray("installabilityErrors")
            .map { it.asJsonObject["errorId"].asString }

    fun waitForServiceWorkerToControlPage() {
        page.waitForFunction("() => navigator.serviceWorker.controller !== null")
    }

    fun manifestName(): String =
        page.evaluate(
            """
            async () => {
              const manifestUrl = document.querySelector('link[rel="manifest"]').href;
              return (await (await fetch(manifestUrl)).json()).name;
            }
            """.trimIndent(),
        ) as String

    fun download(relativeUrl: String): ByteArray = page.request().get(page.url() + relativeUrl).body()

    fun cacheNames(): List<String> = (page.evaluate("() => caches.keys()") as List<*>).map { it as String }

    fun goOffline() {
        browser.setOffline(true)
    }

    fun reload() {
        page.reload()
    }

    fun title(): String = page.title()

    fun reloadUntilTitleIs(title: String) {
        repeat(MAX_RELOADS) {
            page.reload()
            if (page.title() == title) return
            page.waitForTimeout(MILLISECONDS_BETWEEN_RELOADS)
        }
    }

    fun hasStartedApp(): Boolean = runCatching { page.locator("canvas").waitFor() }.isSuccess

    override fun close() {
        browser.close()
        playwright.close()
        profileDir.deleteRecursively()
    }

    companion object {
        private const val MAX_RELOADS = 10
        private const val MILLISECONDS_BETWEEN_RELOADS = 1000.0

        fun open(): Chromium =
            Chromium(
                playwright = Playwright.create(),
                profileDir = createTempDirectory(prefix = "chromium-profile").toFile(),
            )
    }
}
