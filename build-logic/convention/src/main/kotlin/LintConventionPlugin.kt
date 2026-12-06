import com.xbot.kotogram.convention.applyPlugin
import com.xbot.kotogram.convention.configureDetekt
import com.xbot.kotogram.convention.configureSpotless
import com.xbot.kotogram.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project

class LintConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            applyPlugin(libs.plugins.spotless)
            applyPlugin(libs.plugins.detekt)
            configureSpotless()
            configureDetekt()
        }
    }
}
