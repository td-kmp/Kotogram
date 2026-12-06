import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.android.multiplatform.library)
    alias(libs.plugins.kotogram.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {

    android {}

    iosArm64()
    iosSimulatorArm64()

    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    compilerOptions {
        optIn.add("com.xbot.kotogram.core.designsystem.theme.InternalDesignSystemApi")
    }

    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    dependencies {
        api(projects.core.designsystem.theme)
        api(projects.core.resources)
        api(libs.coil.compose.core)
        implementation(projects.core.designsystem.icons)
        implementation(libs.okio)
        implementation(libs.androidx.graphics.shapes)
        implementation(libs.androidx.lifecycle.runtime.compose)
        implementation(libs.compottie)
        implementation(libs.compottie.dot)
        implementation(libs.haze)
        implementation(libs.haze.blur)
        implementation(libs.qrose)
        implementation(libs.qrose.encoder.matrix)
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
        }
        wasmJsMain.dependencies {
            implementation(libs.kotlinx.browser)
        }
        jvmMain.dependencies {
            implementation(projects.core.designsystem.appkit)
            implementation(libs.nucleus.window.runtime)
        }
    }
}
