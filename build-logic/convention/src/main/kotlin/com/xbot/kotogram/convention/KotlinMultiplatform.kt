package com.xbot.kotogram.convention

import com.android.build.api.withAndroid
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

internal fun Project.configureKotlinMultiplatform() {
    val kotlin = extensions.getByType<KotlinMultiplatformExtension>()
    configureKotlin(kotlin)
    kotlin.applyKotogramHierarchy()
    kotlin.sourceSets.named("commonTest") {
        dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
    kotlin.targets.withType<KotlinNativeTarget>().configureEach {
        compilations.configureEach {
            compileTaskProvider.configure { compilerOptions.optIn.add("kotlinx.cinterop.ExperimentalForeignApi") }
        }
    }
    withPlugin(libs.plugins.android.multiplatform.library) { configureAndroidLibrary(kotlin) }
    withPlugin(libs.plugins.compose.multiplatform) { configureComposeMultiplatform(kotlin) }
    withPlugin(libs.plugins.nna) { configureNna(kotlin) }
}

@OptIn(ExperimentalKotlinGradlePluginApi::class)
private fun KotlinMultiplatformExtension.applyKotogramHierarchy() {
    applyDefaultHierarchyTemplate {
        common {
            group("nonWeb") {
                withJvm()
                withAndroid()
                group("native")
            }
            group("skiko") {
                withJvm()
                group("ios")
                group("web")
            }
        }
    }
}
