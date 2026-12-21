package dev.yuyuyuyuyu.composepwa

@RequiresOptIn(
    message =
        "injectManifest mode is experimental. The files it creates and how it builds may change in any release. " +
            "To use it anyway, put @OptIn(ExperimentalInjectManifest::class) on the composePwa block.",
    level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
annotation class ExperimentalInjectManifest
