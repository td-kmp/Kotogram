import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.w3c.dom.events.Event

// Adapted from Telegram Web A's useBackgroundMode: in the foreground while the window has focus.
internal fun windowFocus(): Flow<Boolean> = callbackFlow {
    val focus: (Event) -> Unit = { trySend(true) }
    val blur: (Event) -> Unit = { trySend(false) }
    window.addEventListener(FOCUS, focus)
    window.addEventListener(BLUR, blur)
    trySend(document.hasFocus())
    awaitClose {
        window.removeEventListener(FOCUS, focus)
        window.removeEventListener(BLUR, blur)
    }
}

private const val FOCUS = "focus"
private const val BLUR = "blur"
