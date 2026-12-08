package com.xbot.kotogram.core.telegram.notices

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.AgeVerificationParameters
import io.xbot.tdlib.api.JsonValue
import io.xbot.tdlib.api.SuggestedAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface NoticesRepository {
    val suggestedActions: StateFlow<List<SuggestedAction>>

    val freezeState: StateFlow<FreezeState>

    val ageVerificationParameters: StateFlow<AgeVerificationParameters?>

    fun applicationConfig(): Flow<Loadable<JsonValue>>

    suspend fun hideSuggestedAction(action: SuggestedAction): Either<TelegramError, Unit>
}
