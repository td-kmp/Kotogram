package com.xbot.kotogram.convention

import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.HasConfigurableKotlinCompilerOptions
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension

internal const val KOTOGRAM_JDK = 25

// Workaround: local type aliases and companion blocks are left out, they would mark every binary pre-release.
private val KOTOGRAM_COMPILER_ARGS = listOf(
    "-Xcollection-literals",
    "-Xcontext-sensitive-resolution",
    "-Xexplicit-context-arguments",
    "-Xexpect-actual-classes",
    "-Xname-based-destructuring=name-mismatch",
    "-Xreturn-value-checker=check",
)

internal fun Project.configureKotlin(kotlin: KotlinProjectExtension) {
    kotlin.jvmToolchain(KOTOGRAM_JDK)
    (kotlin as HasConfigurableKotlinCompilerOptions<*>).compilerOptions.freeCompilerArgs.addAll(KOTOGRAM_COMPILER_ARGS)
}
