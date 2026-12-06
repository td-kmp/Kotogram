package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateSpeechRecognitionTrial

internal object SpeechRecognitionReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState = if (update is UpdateSpeechRecognitionTrial) state.copy(speechRecognitionTrial = update) else state
}
