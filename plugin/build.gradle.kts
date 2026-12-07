import com.vanniktech.maven.publish.GradlePublishPlugin

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.gradlePluginPublish)
    `java-gradle-plugin`
    alias(libs.plugins.vanniktechMavenPublish)
    alias(libs.plugins.nodeGradle)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

ktlint {
    version = libs.versions.ktlintCli.get()
}

kotlin {
    jvmToolchain(21)
}

group = "dev.yuyuyuyuyu"
version = (findProperty("version") as String?)
    ?.takeIf { it.isNotBlank() && it != "unspecified" }
    ?: "0.0.0-SNAPSHOT"

val functionalTest =
    sourceSets.create("functionalTest") {
        compileClasspath += sourceSets.main.get().output
        runtimeClasspath += sourceSets.main.get().output
    }

gradlePlugin {
    testSourceSets(functionalTest)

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
    testRuntimeOnly(libs.junit.platformLauncher)

    "functionalTestImplementation"(platform(libs.junit.bom))
    "functionalTestImplementation"(libs.junit.jupiter)
    "functionalTestImplementation"(libs.kotlin.test.junit5)
    "functionalTestImplementation"(libs.kotlinx.serialization.json)
    "functionalTestRuntimeOnly"(libs.junit.platformLauncher)
}

val functionalTestRepository =
    layout.buildDirectory
        .dir("functional-test-repository")
        .get()
        .asFile
        .toURI()

publishing {
    repositories {
        maven {
            name = "functionalTest"
            url = functionalTestRepository
        }
    }
}

tasks.test {
    useJUnitPlatform()
}

val functionalTestTask =
    tasks.register<Test>("functionalTest") {
        group = "verification"
        testClassesDirs = functionalTest.output.classesDirs
        classpath = functionalTest.runtimeClasspath
        useJUnitPlatform()
        maxParallelForks = (Runtime.getRuntime().availableProcessors() / 4).coerceAtLeast(1)
        dependsOn("publishAllPublicationsToFunctionalTestRepository")
        systemProperty("composePwa.functionalTestRepository", functionalTestRepository.toString())
        systemProperty("composePwa.version", version.toString())
        systemProperty("composePwa.npmToolingDirectory", rootDir.absolutePath)
        systemProperty("composePwa.testKitRoot", temporaryDir.resolve("test-kits").absolutePath)
        inputs.files(rootDir.resolve("package-lock.json"), rootDir.resolve("eslint.config.mjs"))
    }

tasks.check {
    dependsOn(functionalTestTask)
}

mavenPublishing {
    configure(GradlePublishPlugin())
}
