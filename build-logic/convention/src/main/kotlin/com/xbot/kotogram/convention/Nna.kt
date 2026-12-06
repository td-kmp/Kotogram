package com.xbot.kotogram.convention

import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

internal fun Project.configureNna(kotlin: KotlinMultiplatformExtension) {
    useIntellijCoroutinesInNna()
    keepNnaBridgesWithTheirTarget(kotlin)
}

// Workaround: NNA 0.8.0 parses with Kotlin 2.5's compiler, which needs IntelliJ's coroutines fork on that classpath.
private fun Project.useIntellijCoroutinesInNna() {
    val coroutines = libs.intellij.coroutines.get().toString()
    configurations.named { it == "knePsiClasspath" }.configureEach {
        resolutionStrategy.dependencySubstitution {
            substitute(module("org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm")).using(module(coroutines))
        }
    }
}

// Workaround: NNA puts its bridges into nativeMain when that exists, which K2 compiles apart from the code they call.
private fun Project.keepNnaBridgesWithTheirTarget(kotlin: KotlinMultiplatformExtension) {
    afterEvaluate {
        val nativeMain = kotlin.sourceSets.findByName("nativeMain") ?: return@afterEvaluate
        val target = kotlin.targets.withType<KotlinNativeTarget>().firstOrNull() ?: return@afterEvaluate
        val bridges = layout.buildDirectory.dir("generated/kne/nativeBridges").get().asFile
        nativeMain.kotlin.setSrcDirs(nativeMain.kotlin.srcDirs - bridges)
        kotlin.sourceSets.getByName("${target.name}Main").kotlin.srcDir(bridges)
    }
}
