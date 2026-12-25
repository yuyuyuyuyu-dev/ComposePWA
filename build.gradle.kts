import com.vanniktech.maven.publish.GradlePublishPlugin
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.gradlePluginPublish)
    `java-gradle-plugin`
    alias(libs.plugins.vanniktechMavenPublish)
    alias(libs.plugins.nodeGradle)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.versionCatalogUpdate)
}

ktlint {
    version = libs.versions.ktlintCli.get()
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        optIn.add("dev.yuyuyuyuyu.composepwa.ExperimentalInjectManifest")
    }
}

group = "dev.yuyuyuyuyu"
version = (findProperty("version") as String?)
    ?.takeIf { it.isNotBlank() && it != "unspecified" }
    ?: "0.0.0-SNAPSHOT"

gradlePlugin {
    website = "https://github.com/yuyuyuyuyu-dev/ComposePWA#readme"
    vcsUrl = "https://github.com/yuyuyuyuyu-dev/ComposePWA"

    plugins {
        create("ComposePWA") {
            id = "dev.yuyuyuyuyu.composepwa"
            displayName = "ComposePWA"
            description =
                "This Gradle plugin provides a Gradle Task, that build your Compose Multiplatform Web App as a PWA."
            tags = listOf("compose multiplatform", "web", "pwa")
            implementationClass = "dev.yuyuyuyuyu.composepwa.ComposePwa"
        }
    }
}

dependencies {
    implementation(gradleApi())
    implementation(gradleKotlinDsl())
    implementation(localGroovy())
    implementation(libs.nodeGradle.plugin)
    implementation(libs.jsoup)

    compileOnly(libs.kotlin.gradlePlugin)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.archunit)
    testImplementation(libs.kotlinx.serialization.json)
    testImplementation(libs.playwright)
    testRuntimeOnly(libs.junit.platformLauncher)
}

val pluginUnderTestRepository =
    layout.buildDirectory
        .dir("plugin-under-test-repository")
        .get()
        .asFile
        .toURI()

publishing {
    repositories {
        maven {
            name = "pluginUnderTest"
            url = pluginUnderTestRepository
        }
    }
}

val installChromiumForTests by tasks.registering(JavaExec::class) {
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "com.microsoft.playwright.CLI"
    args("install", "--no-shell", "chromium")
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        exceptionFormat = TestExceptionFormat.FULL
    }
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 4).coerceAtLeast(1)
    dependsOn("publishAllPublicationsToPluginUnderTestRepository", installChromiumForTests)
    environment("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")
    systemProperty("composePwa.pluginUnderTestRepository", pluginUnderTestRepository.toString())
    systemProperty("composePwa.version", version.toString())
    systemProperty("composePwa.npmToolingDirectory", rootDir.absolutePath)
    systemProperty("composePwa.testKitRoot", temporaryDir.resolve("test-kits").absolutePath)
    inputs.files(
        rootDir.resolve("package-lock.json"),
        rootDir.resolve("eslint.config.mjs"),
        rootDir.resolve("renovate.json"),
    )
}

mavenPublishing {
    configure(GradlePublishPlugin())
    coordinates(artifactId = "composepwa-gradle-plugin")
}
