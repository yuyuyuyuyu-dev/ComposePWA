package dev.yuyuyuyuyu.composepwa.nonspec

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import kotlin.test.Test

class TestPackagesTest {
    private val testClasses =
        ClassFileImporter()
            .withImportOption(ImportOption.OnlyIncludeTests())
            .importPackages("dev.yuyuyuyuyu.composepwa")

    @Test
    fun `should keep every test in spec or nonspec`() {
        classes()
            .should()
            .resideInAnyPackage("dev.yuyuyuyuyu.composepwa.spec..", "dev.yuyuyuyuyu.composepwa.nonspec..")
            .check(testClasses)
    }

    @Test
    fun `should keep spec independent of nonspec`() {
        noClasses()
            .that()
            .resideInAPackage("dev.yuyuyuyuyu.composepwa.spec..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("dev.yuyuyuyuyu.composepwa.nonspec..")
            .check(testClasses)
    }
}
