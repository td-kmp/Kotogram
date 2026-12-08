package com.xbot.kotogram.core.telegram.auth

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
import io.xbot.tdlib.api.UpdateFileGenerationStart
import io.xbot.tdlib.api.WriteGeneratedFilePart
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// Adapted from TDLib's file generation: a photo in memory becomes a file TDLib asks for once it uploads it.
@ExposeImplBinding
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class GeneratedPhotos(
    private val client: TdClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val store: AccountStore,
) : ManagedOperation {
    private val pending = MutableStateFlow(emptyMap<String, ByteArray>())

    @OptIn(ExperimentalUuidApi::class)
    fun add(jpeg: ByteArray): InputFile {
        val conversion = CONVERSION_PREFIX + Uuid.random()
        pending.update { it + (conversion to jpeg) }
        return InputFileGenerated(
            originalPath = "photo.jpg",
            conversion = conversion,
            expectedSize = jpeg.size.toLong(),
        )
    }

    override fun start() {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            store.actionsOf<UpdateFileGenerationStart>().collect { update ->
                if (update.conversion.startsWith(CONVERSION_PREFIX)) generate(update)
            }
        }
    }

    private suspend fun generate(update: UpdateFileGenerationStart) {
        val jpeg = pending.value[update.conversion]
        val written = jpeg?.let {
            client.request(WriteGeneratedFilePart(generationId = update.generationId, data = it))
        }
        val error = when {
            written == null -> Error(code = FAILED, message = "The photo is no longer in memory")
            written.isLeft() -> Error(code = FAILED, message = written.leftOrNull().toString())
            else -> null
        }
        client.request(FinishFileGeneration(generationId = update.generationId, error = error))
        pending.update { it - update.conversion }
    }

    private companion object {
        const val CONVERSION_PREFIX = "kotogram_photo#"
        const val FAILED = 400
    }
}
