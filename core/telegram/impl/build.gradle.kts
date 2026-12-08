import com.android.build.api.withAndroid
import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.BOOLEAN
import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.INT
import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.STRING
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import java.util.Properties

plugins {
    alias(libs.plugins.android.multiplatform.library)
    alias(libs.plugins.kotogram.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.metro)
    alias(libs.plugins.buildkonfig)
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

    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    dependencies {
        api(projects.core.telegram.api)
        api(libs.androidx.datastore.preferences.core)
        implementation(libs.androidx.datastore.core.okio)
        implementation(libs.okio)
        implementation(libs.kermit)
        implementation(libs.kotlinx.serialization.json)
        implementation(libs.kotlinx.collections.immutable)
        implementation(libs.paginator.cursor)
        api(libs.metrox.viewmodel)
    }

    sourceSets {
        getByName("nonWebMain").dependencies {
            implementation(libs.kotlinx.io.core)
        }
        getByName("webMain").dependencies {
            implementation(libs.kotlinx.browser)
            npm("tdlib-worker", layout.projectDirectory.dir("worker").asFile)
            npm("icu-translit", layout.projectDirectory.dir("icu").asFile)
            npm("kotogram-stream-worker", layout.projectDirectory.dir("stream-worker").asFile)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
        }
        jvmMain.dependencies {
            implementation(libs.icu4j)
            implementation(projects.core.platform.linux)
            implementation(projects.core.platform.macos)
            implementation(projects.core.platform.windows)
        }
    }
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

buildkonfig {
    packageName = "com.xbot.kotogram.core.telegram.account"
    objectName = "TelegramApiConfig"

    defaultConfigs {
        buildConfigField(
            INT,
            "API_ID",
            localProperties.getProperty("telegram.api.id") ?: System.getenv("TELEGRAM_API_ID") ?: "0",
        )
        buildConfigField(
            STRING,
            "API_HASH",
            localProperties.getProperty("telegram.api.hash") ?: System.getenv("TELEGRAM_API_HASH") ?: "",
        )
        buildConfigField(
            INT,
            "TDLIB_LOG_VERBOSITY",
            providers.gradleProperty("tdlib.log.verbosity").orNull
                ?: localProperties.getProperty("tdlib.log.verbosity")
                ?: "2",
        )
        buildConfigField(
            BOOLEAN,
            "USE_TEST_DC",
            providers.gradleProperty("telegram.test.dc").orNull
                ?: localProperties.getProperty("telegram.test.dc")
                ?: "false",
        )
    }
}
