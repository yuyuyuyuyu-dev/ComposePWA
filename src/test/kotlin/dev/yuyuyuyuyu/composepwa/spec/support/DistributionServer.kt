package dev.yuyuyuyuyu.composepwa.spec.support

import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress

class DistributionServer(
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
