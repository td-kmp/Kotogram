import androidx.compose.ui.window.ComposeUIViewController
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.shared.App
import com.xbot.kotogram.shared.applicationInForeground
import com.xbot.kotogram.shared.di.createAppGraph
import com.xbot.kotogram.shared.webproxy.IosWebProxyCarrierHost
import platform.UIKit.UIViewController

private val webProxyCarriers = IosWebProxyCarrierHost()

private val appGraph by lazy { createAppGraph(ApplicationBindings(applicationInForeground(), webProxyCarriers)) }

@Suppress("ktlint:standard:function-naming", "FunctionNaming")
fun MainViewController(): UIViewController {
    return ComposeUIViewController { App(appGraph) }.also { webProxyCarriers.attachContainer(it.view) }
}
