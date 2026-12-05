import androidx.compose.ui.window.ComposeUIViewController
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.shared.App
import com.xbot.kotogram.shared.applicationInForeground
import com.xbot.kotogram.shared.di.initKoin
import org.koin.mp.KoinPlatform
import platform.UIKit.UIViewController

@Suppress("ktlint:standard:function-naming", "FunctionNaming")
fun MainViewController(): UIViewController {
    if (KoinPlatform.getKoinOrNull() == null) initKoin(ApplicationBindings(applicationInForeground()))
    return ComposeUIViewController { App() }
}
