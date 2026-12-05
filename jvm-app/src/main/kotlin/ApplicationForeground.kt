import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

// Adapted from Telegram Desktop's Updates::updateOnline: the window is active and the user gave input lately.
internal class ApplicationForeground {
    val inForeground: StateFlow<Boolean>
        field = MutableStateFlow(false)

    private val lastInput = MutableStateFlow(TimeSource.Monotonic.markNow())

    fun onInput() {
        if (lastInput.value.elapsedNow() >= InputGranularity) lastInput.value = TimeSource.Monotonic.markNow()
    }

    suspend fun follow(isWindowActive: Flow<Boolean>) {
        isWindowActive
            .onEach { if (it) lastInput.value = TimeSource.Monotonic.markNow() }
            .combine(lastInput) { isActive, input -> if (isActive) input else null }
            .collectLatest { input ->
                val remaining = if (input == null) Duration.ZERO else OfflineIdleTimeout - input.elapsedNow()
                inForeground.value = remaining.isPositive()
                delay(remaining)
                inForeground.value = false
            }
    }
}

// Copied from Telegram Desktop's offlineIdleTimeout default and Telegram for macOS's SystemIdleTime() < 30.
private val OfflineIdleTimeout = 30.seconds
private val InputGranularity = 1.seconds
