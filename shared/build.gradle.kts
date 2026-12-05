import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.android.multiplatform.library)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.xbot.kotogram.shared"
        compileSdk {
            version = release(libs.versions.android.compilesdk.get().toInt()) {
                minorApiLevel = libs.versions.android.minorsdk.get().toInt()
            }
        }
        minSdk {
            version = release(libs.versions.android.minsdk.get().toInt())
        }
    }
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

    jvmToolchain(25)

    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.webkit)
        }
        jvmMain.dependencies {
            implementation(libs.nucleus.composewebview)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        commonMain.dependencies {
            api(projects.core.telegram.api)
            implementation(projects.core.telegram.impl)
            implementation(projects.core.designsystem.components)
            implementation(projects.feature.media.data)
            implementation(projects.core.navigation.impl)
            implementation(projects.core.resources)
            implementation(projects.feature.auth.api)
            implementation(projects.feature.auth.data)
            implementation(projects.feature.auth.impl)
            implementation(projects.feature.chats.api)
            implementation(projects.feature.chats.data)
            implementation(projects.feature.chats.impl)
            implementation(projects.feature.language.data)
            implementation(projects.feature.language.impl)
            implementation(projects.feature.settings.api)
            implementation(projects.feature.settings.impl)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.preview)
            implementation(libs.calf.ui)
            implementation(libs.calf.permissions)
            implementation(libs.calf.file.picker)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.viewmodel.navigation3)
            implementation(libs.androidx.navigation3.ui)
            implementation(libs.androidx.navigationevent.compose)
            api(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.navigation3)
            implementation(libs.kermit)
            implementation(libs.kermit.koin)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.ui.tooling)
}
