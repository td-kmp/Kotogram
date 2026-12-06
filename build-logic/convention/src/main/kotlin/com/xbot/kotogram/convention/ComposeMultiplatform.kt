package com.xbot.kotogram.convention

import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget

internal fun Project.configureComposeMultiplatform(kotlin: KotlinMultiplatformExtension) {
    kotlin.sourceSets.named("commonMain") {
        dependencies {
            implementation(libs.compose.preview)
        }
    }
    kotlin.targets.withType<KotlinJvmTarget>().configureEach {
        kotlin.sourceSets.named("${name}Test") {
            dependencies {
                implementation(libs.compose.ui.test)
            }
        }
    }
    androidRuntimeClasspath(libs.compose.ui.tooling)
}
