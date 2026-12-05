import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.xbot.kotogram.core.designsystem.window.KotogramWindow
import com.xbot.kotogram.core.designsystem.window.KotogramWindowScaffold
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.shared.App
import com.xbot.kotogram.shared.di.closeAccounts
import com.xbot.kotogram.shared.di.initKoin
import com.xbot.kotogram.shared.webproxy.DesktopWebProxyCarrierHost
import com.xbot.kotogram.shared.webproxy.WebProxyCarriers
import dev.nucleusframework.application.nucleusApplication
import dev.nucleusframework.window.macOSLargeCornerRadius
import kotlinx.coroutines.runBlocking
import org.koin.core.context.stopKoin

private val InitialWindowSize = DpSize(1000.dp, 640.dp)
private val MinimumWindowSize = DpSize(576.dp, 480.dp)

fun main(args: Array<String>) {
    val foreground = ApplicationForeground()
    val webProxyCarriers = DesktopWebProxyCarrierHost()
    initKoin(ApplicationBindings(foreground.inForeground, webProxyCarriers))
    Runtime.getRuntime().addShutdownHook(
        Thread {
            runBlocking { closeAccounts() }
            stopKoin()
        },
    )
    nucleusApplication(args) {
        KotogramWindow(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(
                position = WindowPosition(Alignment.Center),
                size = InitialWindowSize,
            ),
            title = "Kotogram",
            minimumSize = MinimumWindowSize,
        ) {
            val windowInfo = LocalWindowInfo.current
            LaunchedEffect(windowInfo) { foreground.follow(snapshotFlow { windowInfo.isWindowFocused }) }
            KotogramWindowScaffold(
                Modifier
                    .macOSLargeCornerRadius()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                foreground.onInput()
                            }
                        }
                    }.onPreviewKeyEvent {
                        foreground.onInput()
                        false
                    },
            ) {
                Box(Modifier.fillMaxSize()) {
                    App()
                    WebProxyCarriers(webProxyCarriers)
                }
            }
        }
    }
}
