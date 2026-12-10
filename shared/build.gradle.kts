import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.android.multiplatform.library)
    alias(libs.plugins.kotogram.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.metro)
}

kotlin {
    android {}
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "SharedUI"
            isStatic = true
            binaryOption("bundleId", "com.xbot.kotogram.sharedui")
        }
    }

    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.webkit)
            implementation(libs.androidx.work.runtime)
        }
        jvmMain.dependencies {
            implementation(libs.nucleus.webview)
            implementation(libs.nucleus.notification.common)
        }
        commonMain.dependencies {
            api(projects.core.telegram.api)
            // Workaround: the apps create the graph, so they compile against its supertypes from impl and Metro.
            api(projects.core.telegram.impl)
            api(libs.metro.runtime)
            implementation(projects.core.designsystem.components)
            implementation(projects.core.designsystem.icons)
            implementation(projects.core.media)
            implementation(projects.core.navigation.impl)
            implementation(projects.core.resources)
            implementation(projects.feature.auth.api)
            implementation(projects.feature.auth.impl)
            implementation(projects.feature.chats.api)
            implementation(projects.feature.chats.impl)
            implementation(projects.feature.settings.api)
            implementation(projects.feature.settings.impl)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.calf.ui)
            implementation(libs.calf.permissions)
            implementation(libs.calf.file.picker)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.viewmodel.navigation3)
            implementation(libs.androidx.navigation3.ui)
            implementation(libs.compose.material3.adaptive.navigation3)
            implementation(libs.androidx.navigationevent.compose)

            implementation(libs.metrox.viewmodel.compose)
            implementation(libs.kermit)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
