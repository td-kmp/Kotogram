package com.xbot.kotogram.core.telegram.localization

import arrow.core.Either
import arrow.core.raise.either
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.AppClient
import com.xbot.kotogram.core.telegram.extensions.applying
import com.xbot.kotogram.core.telegram.extensions.changes
import com.xbot.kotogram.core.telegram.extensions.toMap
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.DeleteLanguagePack
import io.xbot.tdlib.api.GetLanguagePackInfo
import io.xbot.tdlib.api.GetLanguagePackStrings
import io.xbot.tdlib.api.GetLocalizationTargetInfo
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.LanguagePackStringValue
import io.xbot.tdlib.api.LocalizationTargetInfo
import io.xbot.tdlib.api.UpdateLanguagePackStrings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue

// Adapted from TelegramCore's Localizations: one language for the app, its strings kept by TDLib's database.
@Suppress("TooManyFunctions")
@Inject
@ExposeImplBinding
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DefaultLocalizationRepository(
    @ForScope(AppScope::class) private val appScope: CoroutineScope,
    private val client: AppClient,
    private val store: ChosenLanguageStore,
    private val platform: PlatformLanguage? = null,
) : LocalizationRepository {
    private val logger = Logger.withTag("LocalizationRepository")
    private val mutex = Mutex()
    private val restored = CompletableDeferred<Unit>()
    private val chosen = MutableStateFlow<LanguagePackInfo?>(null)
    private val localizationListChanged = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    override val state: StateFlow<LanguageState>
        field = MutableStateFlow<LanguageState>(LanguageState.Loading)

    val languagePackId: Flow<String> = flow {
        restored.await()
        emitAll(chosen.map { it?.id.orEmpty() })
    }.distinctUntilChanged()

    init {
        appScope.launch {
            mutex.withLock { restore() }
            platform?.languagePackId?.filterNotNull()?.collect(::follow)
        }
    }

    override fun synchronizedLocalizationListState(): Flow<LocalizationTargetInfo> = channelFlow {
        launch(start = CoroutineStart.UNDISPATCHED) {
            localizationListChanged.collect { localizationTargetInfo(onlyLocal = true)?.let { send(it) } }
        }
        localizationTargetInfo(onlyLocal = true)?.let { send(it) }
        localizationTargetInfo(onlyLocal = false)?.let { send(it) }
    }

    override suspend fun requestLocalizationPreview(languagePackId: String): Either<TelegramError, LanguagePackInfo> =
        client.send(GetLanguagePackInfo(languagePackId = languagePackId))

    override suspend fun downloadAndApplyLocalization(languagePackId: String): Either<TelegramError, Unit> =
        appScope.async {
            mutex.withLock { apply(languagePackId) }.onRight { platform?.sync(chosenLanguagePackId()) }
        }.await()

    override suspend fun removeSavedLocalization(languagePackId: String): Either<TelegramError, Unit> =
        client.send(DeleteLanguagePack(languagePackId = languagePackId))
            .map { }
            .onRight { localizationListChanged.emit(Unit) }

    suspend fun onStringsChanged(update: UpdateLanguagePackStrings) = mutex.withLock {
        val info = chosen.value?.takeIf { update.changes(it) } ?: return@withLock
        val loaded = (state.value as? LanguageState.Loaded)?.pack
        val updated = if (loaded == null || update.strings.isEmpty()) {
            downloadLocalization(info).getOrNull()
        } else {
            loaded.applying(update)
        }
        if (updated != null) state.value = LanguageState.Loaded(updated)
    }

    private suspend fun restore() {
        val info = store.load()
        chosen.value = info
        restored.complete(Unit)
        if (info == null) {
            state.value = LanguageState.Bundled
            return
        }
        val bundledMeanwhile = appScope.launch {
            delay(RESTORE_TIMEOUT)
            state.compareAndSet(LanguageState.Loading, LanguageState.Bundled)
        }
        state.value = downloadLocalization(info).fold(
            ifLeft = { LanguageState.Bundled },
            ifRight = LanguageState::Loaded,
        )
        bundledMeanwhile.cancel()
    }

    private suspend fun follow(languagePackId: String) {
        val followed = mutex.withLock { languagePackId == chosenLanguagePackId() || apply(languagePackId).isRight() }
        if (followed) platform?.sync(chosenLanguagePackId())
    }

    private suspend fun apply(languagePackId: String): Either<TelegramError, Unit> = either {
        if (languagePackId == BUNDLED_LANGUAGE_PACK_ID) {
            choose(info = null)
            state.value = LanguageState.Bundled
        } else {
            val info = requestLocalizationPreview(languagePackId).bind()
            val pack = downloadLocalization(info).bind()
            choose(info)
            state.value = LanguageState.Loaded(pack)
        }
        localizationListChanged.emit(Unit)
    }

    private suspend fun choose(info: LanguagePackInfo?) {
        store.save(info)
        chosen.value = info
    }

    private suspend fun downloadLocalization(info: LanguagePackInfo): Either<TelegramError, LanguagePack> {
        val (value, duration) = measureTimedValue {
            either {
                val primary = strings(info.id).bind()
                val secondary = info.baseLanguagePackId.takeIf { it.isNotEmpty() }?.let { strings(it).bind() }
                LanguagePack(info, strings = primary, baseStrings = secondary.orEmpty())
            }
        }
        value.fold(
            ifLeft = { logger.e { "Language pack ${info.id} can't be read: $it" } },
            ifRight = { logger.d { "Language pack ${info.id}: ${it.strings.size} strings in $duration" } },
        )
        return value
    }

    private suspend fun strings(languagePackId: String): Either<TelegramError, Map<String, LanguagePackStringValue>> =
        client.send(GetLanguagePackStrings(languagePackId = languagePackId, keys = [])).map { it.toMap() }

    private suspend fun localizationTargetInfo(onlyLocal: Boolean): LocalizationTargetInfo? =
        client.send(GetLocalizationTargetInfo(onlyLocal = onlyLocal))
            .onLeft { logger.e { "The list of languages can't be read: $it" } }
            .getOrNull()

    private fun chosenLanguagePackId(): String = chosen.value?.id ?: BUNDLED_LANGUAGE_PACK_ID

    private companion object {
        val RESTORE_TIMEOUT = 3.seconds
    }
}
