import org.gradle.initialization.DependenciesAccessors
import org.gradle.kotlin.dsl.support.serviceOf

plugins {
    `kotlin-dsl`
}

// Workaround: compileOnly, so the root's `apply false` keeps each plugin's version and modules can still `alias` them.
dependencies {
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.compose.gradle.plugin)
    compileOnly(libs.spotless.gradle.plugin)
    compileOnly(libs.detekt.gradle.plugin)
    // Workaround: the version catalog's generated accessors, so the plugins read `libs` as build scripts do.
    gradle.serviceOf<DependenciesAccessors>().classes.asFiles.forEach {
        compileOnly(files(it.absolutePath))
    }
}

tasks.validatePlugins {
    enableStricterValidation = true
}

gradlePlugin {
    plugins {
        register("kotlinMultiplatform") {
            id = libs.plugins.kotogram.kotlin.multiplatform.get().pluginId
            implementationClass = "KotlinMultiplatformConventionPlugin"
        }
        register("kotlinJvm") {
            id = libs.plugins.kotogram.kotlin.jvm.get().pluginId
            implementationClass = "KotlinJvmConventionPlugin"
        }
        register("androidApplication") {
            id = libs.plugins.kotogram.android.application.get().pluginId
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("lint") {
            id = libs.plugins.kotogram.lint.get().pluginId
            implementationClass = "LintConventionPlugin"
        }
    }
}
