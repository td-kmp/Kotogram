import androidx.compose.ui.window.ComposeUIViewController
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.shared.KotogramApp
import com.xbot.kotogram.shared.applicationInForeground
import com.xbot.kotogram.shared.di.createAppGraph
import com.xbot.kotogram.shared.webproxy.IosWebProxyCarrierHost
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

private val webProxyCarriers = IosWebProxyCarrierHost()

@OptIn(ExperimentalNativeApi::class)
private val appGraph by lazy {
    createAppGraph(
        ApplicationBindings(applicationInForeground(), webProxyCarriers, isDebuggable = Platform.isDebugBinary),
    )
}

@Suppress("ktlint:standard:function-naming", "FunctionNaming")
fun MainViewController(): UIViewController {
    return ComposeUIViewController {
        KotogramApp(appGraph)
    }.also { webProxyCarriers.attachContainer(it.view) }
}
