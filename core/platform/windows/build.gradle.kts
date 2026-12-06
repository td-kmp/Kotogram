plugins {
    alias(libs.plugins.kotogram.kotlin.multiplatform)
    alias(libs.plugins.nna)
}

kotlin {
    jvm()
    mingwX64 {
        compilations.getByName("main").cinterops.create("netlistmgr")
        compilations.getByName("main").cinterops.create("wincred")
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
        }
        named("mingwX64Main") {
            languageSettings {
                optIn("kotlinx.coroutines.DelicateCoroutinesApi")
                optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
                optIn("kotlin.concurrent.atomics.ExperimentalAtomicApi")
            }
        }
    }
}

kotlinNativeExport {
    nativeLibName = "WindowsPlatform"
    // Workaround: without it the proxies' package is that of the first source file by path.
    nativePackage = "com.xbot.kotogram.core.platform.windows"
}
