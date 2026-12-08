package com.xbot.kotogram.core.telegram.resources

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.Error
import io.xbot.tdlib.api.FinishFileGeneration
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.InputFileGenerated
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateFileGenerationStart
import io.xbot.tdlib.api.UpdateFileGenerationStop
import io.xbot.tdlib.client.TdClient
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// Adapted from Telegram X's TdlibFileGenerationManager: a picked file TDLib can't open is copied where TDLib asks.
@ExposeImplBinding
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class GeneratedFiles(
    private val client: TdClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val store: AccountStore,
) : ManagedOperation {
    private val pending = MutableStateFlow(emptyMap<String, suspend (String) -> Unit>())
    private val running = MutableStateFlow(persistentMapOf<Long, Job>())

    @OptIn(ExperimentalUuidApi::class)
    fun add(
        name: String,
        size: Long,
        write: suspend (destinationPath: String) -> Unit,
    ): InputFile {
        val conversion = CONVERSION_PREFIX + Uuid.random()
        pending.update { it + (conversion to write) }
        return InputFileGenerated(originalPath = name, conversion = conversion, expectedSize = size)
    }

    override fun start() {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            store.actionsOf<Update>().collect { update ->
                when (update) {
                    is UpdateFileGenerationStart -> if (update.conversion.startsWith(CONVERSION_PREFIX)) {
                        val job = launch(start = CoroutineStart.LAZY) { generate(update) }
                        running.update { it.putting(update.generationId, job) }
                        job.invokeOnCompletion { running.update { all -> all.removing(update.generationId) } }
                        job.start()
                    }

                    // Adapted from Telegram X's Tdlib.updateFileGenerationStop: what TDLib no longer needs is cancelled.
                    is UpdateFileGenerationStop -> running.value[update.generationId]?.cancel()

                    else -> Unit
                }
            }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun generate(update: UpdateFileGenerationStart) {
        val write = pending.value[update.conversion]
        val error = if (write == null) {
            Error(code = FAILED, message = "The file is no longer available")
        } else {
            try {
                write(update.destinationPath)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.w(e) { "A picked file wasn't copied" }
                Error(code = FAILED, message = e.message ?: "The file can't be read")
            }
        }
        client.request(FinishFileGeneration(generationId = update.generationId, error = error))
        pending.update { it - update.conversion }
    }

    private companion object {
        const val CONVERSION_PREFIX = "kotogram_file#"
        const val FAILED = 400
    }
}
