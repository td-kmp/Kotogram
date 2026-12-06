package com.xbot.kotogram.convention

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension

internal fun Project.configureAndroidApplication() {
    extensions.configure<ApplicationExtension> {
        compileSdk {
            version = release(libs.versions.android.compilesdk.get().toInt()) {
                minorApiLevel = libs.versions.android.minorsdk.get().toInt()
            }
        }
        defaultConfig {
            minSdk {
                version = release(libs.versions.android.minsdk.get().toInt())
            }
            targetSdk {
                version = release(libs.versions.android.targetsdk.get().toInt())
            }
        }
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_21
            targetCompatibility = JavaVersion.VERSION_21
        }
    }
    configureKotlin(extensions.getByName("kotlin") as KotlinProjectExtension)
    withPlugin(libs.plugins.compose.compiler) {
        dependencies {
            debugImplementation(libs.compose.ui.tooling)
        }
    }
}
