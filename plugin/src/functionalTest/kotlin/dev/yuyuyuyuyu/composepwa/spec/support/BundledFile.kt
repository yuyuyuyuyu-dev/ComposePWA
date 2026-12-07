package dev.yuyuyuyuyu.composepwa.spec.support

fun readBundledFile(fileName: String): String =
    checkNotNull(WebApp::class.java.getResource("/$fileName")) { "$fileName is not bundled with ComposePWA" }.readText()
