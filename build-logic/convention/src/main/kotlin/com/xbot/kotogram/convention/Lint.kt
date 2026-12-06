package com.xbot.kotogram.convention

import com.diffplug.gradle.spotless.SpotlessExtension
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileTree
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

internal fun Project.configureSpotless() {
    val ktlint = libs.versions.ktlint.get()
    extensions.configure<SpotlessExtension> {
        kotlin {
            target(sourceTree("**/src/**/*.kt"))
            ktlint(ktlint)
        }
        kotlinGradle {
            target(sourceTree("**/*.gradle.kts"))
            ktlint(ktlint)
        }
    }
}

internal fun Project.configureDetekt() {
    dependencies {
        detektPlugins(libs.detekt.rules.compose)
    }
    extensions.configure<DetektExtension> {
        buildUponDefaultConfig.set(true)
        config.setFrom(file("config/detekt/detekt.yml"))
        basePath.set(projectDir)
        baseline.set(file("config/detekt/baseline.xml"))
        parallel.set(true)
        source.setFrom(sourceTree("**/src/**/*.kt"))
    }
}

private fun Project.sourceTree(pattern: String): ConfigurableFileTree = fileTree(projectDir) {
    include(pattern)
    exclude("**/build/**", "**/.gradle/**", "**/.kotlin/**")
}
