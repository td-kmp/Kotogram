import com.xbot.kotogram.convention.applyPlugin
import com.xbot.kotogram.convention.configureKotlinMultiplatform
import com.xbot.kotogram.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project

// Adapted from tdlib-kmp's TdlibLibraryPlugin: a module declares its targets and plugins, this configures them.
class KotlinMultiplatformConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            applyPlugin(libs.plugins.kotlin.multiplatform)
            configureKotlinMultiplatform()
        }
    }
}
