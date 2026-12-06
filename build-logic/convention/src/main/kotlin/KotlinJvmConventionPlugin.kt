import com.xbot.kotogram.convention.applyPlugin
import com.xbot.kotogram.convention.configureKotlinJvm
import com.xbot.kotogram.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project

class KotlinJvmConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            applyPlugin(libs.plugins.kotlin.jvm)
            configureKotlinJvm()
        }
    }
}
