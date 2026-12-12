package dev.yuyuyuyuyu.composepwa.nonspec

import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Playwright
import com.sun.net.httpserver.HttpServer
import dev.yuyuyuyuyu.composepwa.spec.support.WebApp
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertEquals

class BrowserRecognitionTest {
    @field:TempDir
    lateinit var projectDir: File

    private val wasmDistribution get() = projectDir.resolve("build/dist/wasmJs/productionExecutable")

    @Test
    fun `should build an app that Chromium can install`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")

        withChromium { chromium ->
            val page = chromium.pages().first()
            DistributionServer(rootDir = wasmDistribution).use { server ->
                // Act
                page.navigate(server.url)
                val installabilityErrors =
                    chromium
                        .newCDPSession(page)
                        .send("Page.getInstallabilityErrors")
                        .getAsJsonArray("installabilityErrors")
                        .map { it.asJsonObject["errorId"].asString }

                // Assert
                assertEquals(expected = emptyList(), actual = installabilityErrors)
            }
        }
    }

    @Test
    fun `should start the app offline after the first visit`() {
        // Arrange
        val webApp = WebApp.create(projectDir = projectDir)
        webApp.writeIndexHtml(sourceSetName = "webMain")
        webApp.runTasks("wasmJsBrowserDistribution")

        withChromium { chromium ->
            val page = chromium.pages().first()
            val pageErrors = mutableListOf<String>()
            page.onPageError { pageErrors += it }
            DistributionServer(rootDir = wasmDistribution).use { server ->
                page.navigate(server.url)
                page.waitForFunction("() => navigator.serviceWorker.controller !== null")
            }

            // Act
            chromium.setOffline(true)
            page.reload()

            // Assert
            page.locator("canvas").waitFor()
            assertEquals(
                expected = "cache-storage",
                actual = page.evaluate("() => performance.getEntriesByType('navigation')[0].deliveryType"),
            )
            assertEquals(expected = emptyList(), actual = pageErrors)
        }
    }

    private fun withChromium(useChromium: (BrowserContext) -> Unit) {
        Playwright.create().use { playwright ->
            playwright
                .chromium()
                .launchPersistentContext(
                    projectDir.resolve("chromium-profile").toPath(),
                    BrowserType.LaunchPersistentContextOptions().setChannel("chromium"),
                ).use(useChromium)
        }
    }
}

private class DistributionServer(
    rootDir: File,
) : AutoCloseable {
    private val server =
        HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/") { exchange ->
                val requestedPath = exchange.requestURI.path.removePrefix("/")
                val file = rootDir.resolve(requestedPath.ifEmpty { "index.html" })
                if (file.isFile) {
                    exchange.responseHeaders.add("Content-Type", contentTypeOf(file = file))
                    exchange.sendResponseHeaders(200, file.length())
                    exchange.responseBody.use { it.write(file.readBytes()) }
                } else {
                    exchange.sendResponseHeaders(404, -1)
                }
                exchange.close()
            }
            start()
        }

    val url: String get() = "http://127.0.0.1:${server.address.port}/"

    override fun close() = server.stop(0)

    private fun contentTypeOf(file: File): String =
        when (file.extension) {
            "html" -> "text/html"
            "js", "mjs" -> "text/javascript"
            "wasm" -> "application/wasm"
            "json" -> "application/json"
            "png" -> "image/png"
            "css" -> "text/css"
            else -> "application/octet-stream"
        }
}
