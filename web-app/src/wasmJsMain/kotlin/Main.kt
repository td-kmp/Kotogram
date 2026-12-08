import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeViewport
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.shared.App
import com.xbot.kotogram.shared.di.createAppGraph
import kotlinx.browser.document
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    whenTheOnlyTab(
        onAcquired = {
            persistStorage()
            val appGraph = createAppGraph(ApplicationBindings(windowFocus()))
            ComposeViewport(document.body!!) { App(appGraph) }
        },
        onBusy = {
            ComposeViewport(document.body!!) {
                KotogramTheme {
                    Surface(Modifier.fillMaxSize()) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Kotogram is already open in another tab")
                        }
                    }
                }
            }
        },
    )
}

// Workaround: two workers on one IndexedDB erase each other's files, so only one tab runs TDLib.
@OptIn(ExperimentalWasmJsInterop::class)
@Suppress("UnusedParameter")
private fun whenTheOnlyTab(
    onAcquired: () -> Unit,
    onBusy: () -> Unit,
): Unit = js(
    """navigator.locks.request("kotogram-tdlib", { ifAvailable: true }, (lock) => {
        if (lock) { onAcquired(); return new Promise(() => {}); }
        onBusy();
    })""",
)

// Workaround: the browser may clear best-effort storage when space runs low, the TDLib databases with it.
@OptIn(ExperimentalWasmJsInterop::class)
private fun persistStorage(): Unit = js("navigator.storage?.persist?.()")
