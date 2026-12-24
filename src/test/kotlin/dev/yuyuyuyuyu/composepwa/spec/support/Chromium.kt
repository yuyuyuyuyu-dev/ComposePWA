package dev.yuyuyuyuyu.composepwa.spec.support

import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import java.io.File
import kotlin.io.path.createTempDirectory

open class Chromium protected constructor() : AutoCloseable {
    private val playwright: Playwright = Playwright.create()
    private val profileDir: File = createTempDirectory(prefix = "chromium-profile").toFile()
    private val browser: BrowserContext =
        playwright
            .chromium()
            .launchPersistentContext(
                profileDir.toPath(),
                BrowserType.LaunchPersistentContextOptions().setChannel("chromium"),
            )
    protected val page: Page = browser.pages().first()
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

    fun serviceWorkerUpdateViaCache(): String =
        page.evaluate(
            """
            async () => {
              const registration = await navigator.serviceWorker.ready;
              return registration.updateViaCache;
            }
            """.trimIndent(),
        ) as String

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

    fun hasCached(relativeUrl: String): Boolean =
        page.evaluate(
            """
            async (relativeUrl) =>
              (await caches.match(relativeUrl, { ignoreSearch: true })) !== undefined
            """.trimIndent(),
            relativeUrl,
        ) as Boolean

    fun goOffline() {
        browser.setOffline(true)
    }

    fun reload() {
        page.reload()
    }

    fun hasStartedApp(): Boolean = runCatching { page.locator("canvas").waitFor() }.isSuccess

    override fun close() {
        browser.close()
        playwright.close()
        profileDir.deleteRecursively()
    }

    companion object {
        fun open(): Chromium = Chromium()
    }
}
